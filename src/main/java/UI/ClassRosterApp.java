package UI;

import Core.School;
import Core.School.*;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.*;
import javax.swing.undo.UndoManager;
import java.awt.*;
import java.io.IOException;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import java.time.LocalDate;
import java.util.*;

/** Teacher-facing offline desktop application. */
public class ClassRosterApp extends JFrame {
    private School school;
    private final CardLayout cards=new CardLayout();
    private final JPanel pages=new JPanel(cards);
    private final JLabel heading=new JLabel("Dashboard");
    private final Map<String,JButton> nav=new LinkedHashMap<>();
    private JTextField search, attendanceDate, scoreField, remarksField;
    private JComboBox<String> rosterSection, sortChoice, attendanceSection, gradeSection, assessmentChoice;
    private JTable studentsTable, sectionTable, attendanceTable, gradeTable;
    private DefaultTableModel studentsModel, sectionModel, attendanceModel, gradeModel;
    private JLabel dashboardStats, activityText, gradeSummary, rosterCount;
    private final javax.swing.Timer searchTimer;
    private final Color navy=new Color(27,43,66), blue=new Color(42,100,192);
    private boolean ready=true;

    public boolean isReady() { return ready; }

    public ClassRosterApp() { this(false); }

    public ClassRosterApp(boolean captureMode) {
        try { school=School.load(); }
        catch (Exception e) {
            JOptionPane.showMessageDialog(null,"Could not load saved data: " + e.getMessage()+"\nThe file was not overwritten.","Storage error",JOptionPane.ERROR_MESSAGE);
            throw new IllegalStateException("Saved data could not be loaded",e);
        }
        setTitle("ClassRoster — Offline Student Management"); setSize(1180,760); setMinimumSize(new Dimension(940,620));
        setLocationRelativeTo(null); setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() { public void windowClosing(java.awt.event.WindowEvent e) { exit(); } });
        searchTimer=new javax.swing.Timer(300,e -> refreshStudents()); searchTimer.setRepeats(false);
        setContentPane(buildShell());
        if (!captureMode) {
            if (!school.hasPassword()) firstRunPassword();
            if (ready) login();
        }
    }
    public void captureScreens(Path directory) throws IOException {
        Files.createDirectories(directory);
        setVisible(true);
        for(String page:new String[]{"Dashboard","Students","Sections","Attendance","Gradebook"}) {
            show(page); validate();
            BufferedImage image=new BufferedImage(getWidth(),getHeight(),BufferedImage.TYPE_INT_RGB);
            Graphics2D g=image.createGraphics(); getContentPane().printAll(g); g.dispose();
            ImageIO.write(image,"png",directory.resolve(page.toLowerCase(Locale.ROOT)+".png").toFile());
        }
        JPanel loginForm=new JPanel(new GridLayout(0,1,0,6));
        loginForm.add(new JLabel("Username:")); loginForm.add(new JTextField("teacher",18));
        loginForm.add(new JLabel("Password:")); loginForm.add(new JPasswordField(18));
        captureDialog(directory,"login",new JOptionPane(loginForm,JOptionPane.QUESTION_MESSAGE,JOptionPane.OK_CANCEL_OPTION),"Teacher login");
        Path sample=Path.of("roster.csv");
        if(Files.exists(sample)) {
            StringBuilder content=new StringBuilder();int valid=0,bad=0;
            for(ImportRow row:school.previewCsv(sample)) {
                if(row.valid()){valid++;content.append("Line ").append(row.line()).append(": ").append(row.student().name()).append('\n');}
                else{bad++;content.append("Line ").append(row.line()).append(": ERROR — ").append(row.error()).append('\n');}
            }
            JTextArea area=new JTextArea(content.toString(),12,58);area.setEditable(false);
            JPanel preview=new JPanel(new BorderLayout());
            preview.add(new JLabel(valid+" valid, "+bad+" rejected. Confirm valid rows?"),BorderLayout.NORTH);
            preview.add(new JScrollPane(area),BorderLayout.CENTER);
            captureDialog(directory,"csv-preview",new JOptionPane(preview,JOptionPane.QUESTION_MESSAGE,JOptionPane.OK_CANCEL_OPTION),"CSV preview");
        }
    }
    private void captureDialog(Path directory,String file,JOptionPane option,String title) throws IOException {
        JDialog dialog=option.createDialog(this,title);dialog.pack();dialog.validate();
        int width=dialog.getWidth(),height=dialog.getHeight();
        BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();dialog.getContentPane().printAll(g);g.dispose();
        ImageIO.write(image,"png",directory.resolve(file+".png").toFile());dialog.dispose();
    }
    private JPanel buildShell() {
        JPanel shell=new JPanel(new BorderLayout()); shell.setBackground(new Color(246,248,252));
        JPanel sidebar=new JPanel(new BorderLayout()); sidebar.setBackground(navy); sidebar.setPreferredSize(new Dimension(210,0));
        JLabel brand=new JLabel("  ClassRoster"); brand.setForeground(Color.WHITE); brand.setFont(new Font("SansSerif",Font.BOLD,21));
        brand.setBorder(BorderFactory.createEmptyBorder(24,10,24,0)); sidebar.add(brand,BorderLayout.NORTH);
        JPanel links=new JPanel(); links.setLayout(new BoxLayout(links,BoxLayout.Y_AXIS));
        links.setBackground(navy); links.setBorder(BorderFactory.createEmptyBorder(10,12,10,12));
        for (String name:new String[]{"Dashboard","Students","Sections","Attendance","Gradebook"}) {
            JButton b=new JButton(name); b.setHorizontalAlignment(SwingConstants.LEFT); b.setFocusPainted(false);
            b.setForeground(Color.WHITE); b.setBackground(navy); b.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
            b.setFont(new Font("SansSerif",Font.PLAIN,14)); b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE,42));
            b.addActionListener(e -> show(name)); links.add(b); links.add(Box.createVerticalStrut(8)); nav.put(name,b);
        }
        sidebar.add(links,BorderLayout.CENTER);
        JPanel bottom=new JPanel(new GridLayout(2,1,0,4)); bottom.setBackground(navy);
        JButton logout=new JButton("Log out"), quit=new JButton("Exit");
        logout.addActionListener(e -> login()); quit.addActionListener(e -> exit()); bottom.add(logout); bottom.add(quit);
        bottom.setBorder(BorderFactory.createEmptyBorder(8,12,16,12)); sidebar.add(bottom,BorderLayout.SOUTH);
        shell.add(sidebar,BorderLayout.WEST);
        JPanel work=new JPanel(new BorderLayout()); work.setBorder(BorderFactory.createEmptyBorder(18,22,18,22));
        heading.setFont(new Font("SansSerif",Font.BOLD,25)); heading.setBorder(BorderFactory.createEmptyBorder(0,0,16,0));
        work.add(heading,BorderLayout.NORTH); work.add(pages,BorderLayout.CENTER); shell.add(work,BorderLayout.CENTER);
        pages.add(buildDashboard(),"Dashboard"); pages.add(buildStudents(),"Students"); pages.add(buildSections(),"Sections");
        pages.add(buildAttendance(),"Attendance"); pages.add(buildGradebook(),"Gradebook"); return shell;
    }
    private JPanel page() { JPanel p=new JPanel(new BorderLayout(0,12)); p.setBackground(Color.WHITE); p.setBorder(BorderFactory.createEmptyBorder(20,20,20,20)); return p; }
    private JPanel row(Component... items) { JPanel p=new JPanel(new FlowLayout(FlowLayout.LEFT,8,3)); p.setOpaque(false); for(Component c:items)p.add(c); return p; }
    private JButton button(String text,Runnable action) { JButton b=new JButton(text); b.setBackground(blue); b.setForeground(Color.WHITE); b.setFocusPainted(false); b.addActionListener(e -> action.run()); return b; }
    private DefaultTableModel model(String... columns) { return new DefaultTableModel(columns,0) { public boolean isCellEditable(int row,int col){return false;} }; }
    private JTable table(DefaultTableModel m) { JTable t=new JTable(m); t.setFont(new Font("SansSerif",Font.PLAIN,13));
        t.getTableHeader().setFont(new Font("SansSerif",Font.BOLD,13)); t.setRowHeight(32); t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); t.setAutoCreateRowSorter(false); return t; }
    private JPanel buildDashboard() {
        JPanel p=page(); dashboardStats=new JLabel(); dashboardStats.setFont(new Font("SansSerif",Font.BOLD,19));
        activityText=new JLabel(); activityText.setVerticalAlignment(SwingConstants.TOP);
        JPanel top=new JPanel(new GridLayout(2,1,0,12)); top.setOpaque(false); top.add(dashboardStats);
        top.add(new JLabel("Recent activity (newest first)")); p.add(top,BorderLayout.NORTH);
        p.add(new JScrollPane(activityText),BorderLayout.CENTER);
        p.add(row(button("Add student",this::editStudent),button("Import CSV",this::importCsv),button("Mark attendance",()->show("Attendance"))),BorderLayout.SOUTH);
        return p;
    }
    private JPanel buildStudents() {
        JPanel p=page(); search=new JTextField(20); rosterSection=new JComboBox<>(); sortChoice=new JComboBox<>(new String[]{"Original order","Bubble sort: name","Selection sort: ID"});
        JButton clear=button("×",()->{search.setText("");rosterSection.setSelectedIndex(0);});
        JPanel filters=row(new JLabel("Search name or ID:"),search,clear,button("Find ID (binary)",this::binarySearch),new JLabel("Section:"),rosterSection,new JLabel("Sort:"),sortChoice);
        search.getDocument().addDocumentListener(changed(()->searchTimer.restart()));
        rosterSection.addActionListener(e -> refreshStudents()); sortChoice.addActionListener(e -> refreshStudents());
        p.add(filters,BorderLayout.NORTH); studentsModel=model("ID","Name","Section","Email"); studentsTable=table(studentsModel);
        p.add(new JScrollPane(studentsTable),BorderLayout.CENTER);
        rosterCount=new JLabel("0 students");
        p.add(row(button("Add",this::editStudent),button("Update",()->editStudent(selectedStudent())),button("Delete",this::deleteStudent),
                button("Import CSV",this::importCsv),button("Export CSV",this::exportCsv),rosterCount),BorderLayout.SOUTH);
        return p;
    }
    private JPanel buildSections() {
        JPanel p=page(); p.add(new JLabel("Create a section, then import its roster or add students individually."),BorderLayout.NORTH);
        sectionModel=model("Section","Students"); sectionTable=table(sectionModel); p.add(new JScrollPane(sectionTable),BorderLayout.CENTER);
        p.add(row(button("Create",this::createSection),button("Rename",this::renameSection),button("Delete",this::deleteSection),
                button("Open roster",this::openSection),button("Import CSV",this::importCsv)),BorderLayout.SOUTH); return p;
    }
    private JPanel buildAttendance() {
        JPanel p=page(); attendanceSection=new JComboBox<>(); attendanceDate=new JTextField(LocalDate.now().toString(),11);
        p.add(row(new JLabel("Section:"),attendanceSection,new JLabel("Date YYYY-MM-DD:"),attendanceDate,
                button("Load",this::refreshAttendance),button("Mark all Present",this::markAllPresent)),BorderLayout.NORTH);
        attendanceModel=model("ID","Student","Status","Note"); attendanceTable=table(attendanceModel);
        p.add(new JScrollPane(attendanceTable),BorderLayout.CENTER);
        p.add(row(button("Mark selected",this::markAttendance),new JLabel("Choose a student, then set Present, Absent, or Late.")),BorderLayout.SOUTH);
        attendanceSection.addActionListener(e -> refreshAttendance()); return p;
    }
    private JPanel buildGradebook() {
        JPanel p=page(); gradeSection=new JComboBox<>(); assessmentChoice=new JComboBox<>();
        p.add(row(new JLabel("Section:"),gradeSection,new JLabel("Assessment:"),assessmentChoice,
                button("New assessment",this::newAssessment),button("Delete assessment",this::deleteAssessment)),BorderLayout.NORTH);
        gradeModel=model("ID","Student","Score","Max","Remarks"); gradeTable=table(gradeModel);
        p.add(new JScrollPane(gradeTable),BorderLayout.CENTER);
        scoreField=new JTextField(7); remarksField=new JTextField(25); gradeSummary=new JLabel("Select a student to see the computed grade.");
        JPanel south=new JPanel(new GridLayout(2,1)); south.setOpaque(false);
        south.add(row(new JLabel("Score:"),scoreField,new JLabel("Remarks:"),remarksField,button("Save score",this::saveGrade)));
        south.add(gradeSummary); p.add(south,BorderLayout.SOUTH);
        gradeSection.addActionListener(e -> refreshAssessments()); assessmentChoice.addActionListener(e -> refreshGrades());
        gradeTable.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showGradeSelection(); });
        return p;
    }
    private void firstRunPassword() {
        while (!school.hasPassword()) {
            JPasswordField pass=new JPasswordField(16), repeat=new JPasswordField(16);
            JPanel form=new JPanel(new GridLayout(0,1)); form.add(new JLabel("Create local teacher password (6+ characters):")); form.add(pass);
            form.add(new JLabel("Repeat password:")); form.add(repeat);
            if (JOptionPane.showConfirmDialog(this,form,"First run setup",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION) { ready=false; dispose(); return; }
            char[] a=pass.getPassword(),b=repeat.getPassword();
            try { if (!Arrays.equals(a,b)) throw new IllegalArgumentException("Passwords do not match."); school.setPassword(a); school.save(); }
            catch(Exception e) { error(e.getMessage()); } finally { Arrays.fill(a,'\0');Arrays.fill(b,'\0'); }
        }
    }
    private void login() {
        if (!school.hasPassword()) return;
        while (true) {
            JTextField user=new JTextField("teacher",16); JPasswordField pass=new JPasswordField(16);
            JPanel form=new JPanel(new GridLayout(0,1,0,5)); form.add(new JLabel("Username:"));form.add(user);form.add(new JLabel("Password:"));form.add(pass);
            if (JOptionPane.showConfirmDialog(this,form,"Teacher login",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION) { ready=false; dispose(); return; }
            char[] secret=pass.getPassword();
            try { if (school.login(user.getText(),secret)) { show("Dashboard"); return; } error("Incorrect username or password."); }
            catch(Exception e) { error(e.getMessage()); } finally { Arrays.fill(secret,'\0'); }
        }
    }
    private void show(String name) {
        heading.setText(name); cards.show(pages,name);
        nav.forEach((key,b)->b.setBackground(key.equals(name)?blue:navy));
        refreshAll();
    }
    private void refreshAll() { refreshSections(); refreshStudents(); refreshDashboard(); refreshAttendance(); refreshAssessments(); }
    private void refreshDashboard() {
        if (dashboardStats==null) return;
        long today=school.attendance.stream().filter(a->a.date.equals(LocalDate.now().toString())&&a.status.equals("Present")).count();
        dashboardStats.setText("Students: " + school.students.size()+"     Sections: "+school.sections.size()+"     Present today: "+today);
        StringBuilder html=new StringBuilder("<html><div style='padding:10px'>");
        for(int i=school.activities.size()-1;i>=Math.max(0,school.activities.size()-15);i--) {
            Activity a=school.activities.get(i); html.append(a.when).append(" — ").append(escape(a.message)).append("<br><br>");
        }
        activityText.setText(html.append("</div></html>").toString());
    }
    private static String escape(String text) { return text.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;"); }
    private void refreshSections() {
        if (sectionModel==null) return;
        sectionModel.setRowCount(0);
        for(Section s:school.sections) sectionModel.addRow(new Object[]{s.name,school.recursiveSectionCount(s)});
        updateCombo(rosterSection,true); updateCombo(attendanceSection,false); updateCombo(gradeSection,false);
    }
    private void updateCombo(JComboBox<String> box,boolean all) {
        if(box==null)return; String selected=(String)box.getSelectedItem(); box.removeAllItems();
        if(all)box.addItem("All sections"); for(Section s:school.sections)box.addItem(s.name);
        if(selected!=null)box.setSelectedItem(selected);
        if(box.getSelectedIndex()<0&&box.getItemCount()>0)box.setSelectedIndex(0);
    }
    private String selectedRosterSection() { String s=(String)rosterSection.getSelectedItem(); return "All sections".equals(s)?null:s; }
    private void refreshStudents() {
        if(studentsModel==null)return;
        java.util.List<Student> rows=school.linearSearch(search.getText(),selectedRosterSection());
        if(sortChoice.getSelectedIndex()==1)rows=school.bubbleByName(rows);
        else if(sortChoice.getSelectedIndex()==2)rows=school.selectionById(rows);
        studentsModel.setRowCount(0);
        for(Student s:rows)studentsModel.addRow(new Object[]{s.id,s.name(),school.sectionOf(s.id),s.email});
        rosterCount.setText(rows.size()+" students");
    }
    private Student selectedStudent() {
        int r=studentsTable.getSelectedRow(); return r<0?null:school.linearById((String)studentsModel.getValueAt(r,0));
    }
    private void binarySearch() {
        String id=JOptionPane.showInputDialog(this,"Enter the exact student ID (YYYY-####):");
        if(id==null)return;
        Student found=school.binaryById(id.trim());
        if(found==null){info("No student found for ID " + id.trim());return;}
        rosterSection.setSelectedItem("All sections");sortChoice.setSelectedIndex(0);search.setText(found.id);refreshStudents();
        if(studentsTable.getRowCount()>0)studentsTable.setRowSelectionInterval(0,0);
        info("Found " + found.name() + " using binary search on an ID-sorted copy.");
    }
    private String selectedSectionName() {
        int r=sectionTable.getSelectedRow(); return r<0?null:(String)sectionModel.getValueAt(r,0);
    }
    private void createSection() {
        String name=JOptionPane.showInputDialog(this,"Section name (example: S.E. 1st Year):");
        if(name==null)return; name=name.trim();
        if(name.isBlank()||school.section(name)!=null) { error("Enter a unique section name.");return; }
        school.sections.add(new Section(name));school.log("Created section "+name); saveAndRefresh();
    }
    private void renameSection() {
        String old=selectedSectionName();if(old==null){error("Select a section.");return;}
        String name=JOptionPane.showInputDialog(this,"New name:",old);if(name==null)return;name=name.trim();
        if(name.isBlank()||(!name.equals(old)&&school.section(name)!=null)){error("Enter a unique section name.");return;}
        school.section(old).name=name;
        for(Assessment a:school.assessments)if(a.section.equals(old))a.section=name;
        for(Grade g:school.grades)if(g.section.equals(old))g.section=name;
        school.log("Renamed section "+old+" to "+name);saveAndRefresh();
    }
    private void deleteSection() {
        String name=selectedSectionName();if(name==null){error("Select a section.");return;}
        Section s=school.section(name);if(!s.studentIds.isEmpty()){error("Move or delete students before deleting this section.");return;}
        if(!confirm("Delete section "+name+"?"))return;
        school.sections.remove(s);school.assessments.removeIf(a->a.section.equals(name));school.grades.removeIf(g->g.section.equals(name));
        school.log("Deleted section "+name);saveAndRefresh();
    }
    private void openSection() {
        String s=selectedSectionName();if(s==null){error("Select a section.");return;}
        show("Students");rosterSection.setSelectedItem(s);
    }
    private void editStudent() { editStudent(null); }
    private void editStudent(Student existing) {
        if(existing==null && school.sections.isEmpty()){error("Create a section first.");return;}
        String[] labels={"Student ID (YYYY-####)","First name *","Middle name","Last name *","Email","Phone (###) ###-####","Address","Birth date (YYYY-MM-DD)","Guardian name","Guardian phone","Notes"};
        String[] values=existing==null?new String[]{school.nextId(),"","","","","","","","","",""}:
                new String[]{existing.id,existing.first,existing.middle,existing.last,existing.email,existing.phone,existing.address,existing.birth,existing.guardian,existing.guardianPhone,existing.notes};
        JTextComponent[] fields=new JTextComponent[labels.length];JPanel form=new JPanel(new GridLayout(0,2,8,7));
        for(int i=0;i<labels.length;i++){
            form.add(new JLabel(labels[i]));
            if(i==6||i==10){
                JTextArea area=new JTextArea(values[i],3,22);area.setLineWrap(true);area.setWrapStyleWord(true);
                fields[i]=area;int limit=i==6?200:500;limit(area,limit);
                JPanel box=new JPanel(new BorderLayout());box.add(new JScrollPane(area),BorderLayout.CENTER);
                JLabel counter=new JLabel(area.getText().length()+" / "+limit,SwingConstants.RIGHT);
                area.getDocument().addDocumentListener(changed(()->counter.setText(area.getText().length()+" / "+limit)));
                box.add(counter,BorderLayout.SOUTH);form.add(box);
            }else if(i==0||i==5||i==7||i==9){
                try{
                    String pattern=i==0?"####-####":i==7?"####-##-##":"(###) ###-####";
                    MaskFormatter mask=new MaskFormatter(pattern);mask.setPlaceholderCharacter('_');
                    JFormattedTextField f=new JFormattedTextField(mask);f.setColumns(22);f.setText(values[i]);
                    fields[i]=f;form.add(f);
                }catch(java.text.ParseException e){throw new IllegalStateException(e);}
            }else{JTextField f=new JTextField(values[i],22);fields[i]=f;form.add(f);}
            fields[i].setToolTipText(labels[i]);enableUndo(fields[i]);
        }
        JComboBox<String> sectionBox=new JComboBox<>();for(Section s:school.sections)sectionBox.addItem(s.name);
        if(existing!=null)sectionBox.setSelectedItem(school.sectionOf(existing.id));
        form.add(new JLabel("Section"));form.add(sectionBox);
        JLabel message=new JLabel(" ");message.setForeground(Color.RED);
        JPanel wrapper=new JPanel(new BorderLayout());wrapper.add(new JScrollPane(form),BorderLayout.CENTER);wrapper.add(message,BorderLayout.SOUTH);
        Object[] options={"Save","Clear","Cancel"};
        while(true){int choice=JOptionPane.showOptionDialog(this,wrapper,existing==null?"Add student":"Update student",JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,options,options[0]);
            if(choice==2||choice==JOptionPane.CLOSED_OPTION)return;
            if(choice==1){for(int i=1;i<fields.length;i++)fields[i].setText("");fields[1].requestFocusInWindow();continue;}
            Student candidate=new Student(fields[0].getText().trim(),fields[1].getText().trim(),fields[2].getText().trim(),fields[3].getText().trim(),
                    fields[4].getText().trim(),optionalMask(fields[5]),fields[6].getText().trim(),optionalMask(fields[7]),
                    fields[8].getText().trim(),optionalMask(fields[9]),fields[10].getText().trim());
            try {
                School.validateStudent(candidate);
                Student duplicate=school.linearById(candidate.id);if(duplicate!=null&&duplicate!=existing)throw new IllegalArgumentException("Student ID already exists.");
                if(existing==null)school.students.add(candidate);
                else {int index=school.students.indexOf(existing);school.students.set(index,candidate);
                    if(!existing.id.equals(candidate.id)){
                        for(Attendance a:school.attendance)if(a.studentId.equals(existing.id))a.studentId=candidate.id;
                        for(Grade g:school.grades)if(g.studentId.equals(existing.id))g.studentId=candidate.id;
                    }
                    for(Section s:school.sections){int pos=s.studentIds.indexOf(existing.id);if(pos>=0)s.studentIds.set(pos,candidate.id);}
                }
                school.assign(candidate.id,(String)sectionBox.getSelectedItem());school.log((existing==null?"Added ":"Updated ")+candidate.name());saveAndRefresh();return;
            }catch(Exception e){message.setText(e.getMessage());}
        }
    }
    private static String optionalMask(JTextComponent field){String value=field.getText().trim();return value.replaceAll("\\D","").isEmpty()?"":value;}
    private static void limit(JTextComponent field,int max){
        ((AbstractDocument)field.getDocument()).setDocumentFilter(new DocumentFilter(){
            public void insertString(FilterBypass fb,int offset,String value,javax.swing.text.AttributeSet a)throws javax.swing.text.BadLocationException{
                if(fb.getDocument().getLength()+value.length()<=max)super.insertString(fb,offset,value,a);}
            public void replace(FilterBypass fb,int offset,int length,String value,javax.swing.text.AttributeSet a)throws javax.swing.text.BadLocationException{
                if(fb.getDocument().getLength()-length+value.length()<=max)super.replace(fb,offset,length,value,a);}
        });
    }
    private static void enableUndo(JTextComponent field){
        UndoManager undo=new UndoManager();field.getDocument().addUndoableEditListener(undo);
        field.getInputMap().put(KeyStroke.getKeyStroke("control Z"),"formUndo");
        field.getInputMap().put(KeyStroke.getKeyStroke("control Y"),"formRedo");
        field.getActionMap().put("formUndo",new AbstractAction(){public void actionPerformed(java.awt.event.ActionEvent e){if(undo.canUndo())undo.undo();}});
        field.getActionMap().put("formRedo",new AbstractAction(){public void actionPerformed(java.awt.event.ActionEvent e){if(undo.canRedo())undo.redo();}});
    }
    private void deleteStudent(){Student s=selectedStudent();if(s==null){error("Select a student.");return;}
        if(confirm("Delete "+s.name()+" and their attendance/grades?")){school.removeStudent(s.id);saveAndRefresh();}}
    private void importCsv(){
        if(school.sections.isEmpty()){error("Create a section first.");return;}
        JComboBox<String> destination=new JComboBox<>();for(Section s:school.sections)destination.addItem(s.name);
        String selected=selectedSectionName();if(selected==null&&rosterSection!=null)selected=selectedRosterSection();
        if(selected!=null)destination.setSelectedItem(selected);
        if(JOptionPane.showConfirmDialog(this,row(new JLabel("Import into section:"),destination),"Choose section",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        JFileChooser chooser=new JFileChooser();chooser.setDialogTitle("Choose roster CSV (first_name,last_name required)");
        if(chooser.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        try {
            java.util.List<ImportRow> rows=school.previewCsv(chooser.getSelectedFile().toPath());
            Queue<ImportRow> pending=new ArrayDeque<>();StringBuilder preview=new StringBuilder();int bad=0;
            for(ImportRow row:rows){if(row.valid()){pending.add(row);preview.append("Line ").append(row.line()).append(": ").append(row.student().name()).append("\n");}
                else{bad++;preview.append("Line ").append(row.line()).append(": ERROR — ").append(row.error()).append("\n");}}
            JTextArea area=new JTextArea(preview.toString(),20,65);area.setEditable(false);
            JPanel view=new JPanel(new BorderLayout());view.add(new JLabel(pending.size()+" valid, "+bad+" rejected. Confirm valid rows?"),BorderLayout.NORTH);view.add(new JScrollPane(area),BorderLayout.CENTER);
            if(pending.isEmpty()||JOptionPane.showConfirmDialog(this,view,"CSV preview",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
            int imported=0;String dest=(String)destination.getSelectedItem();
            Set<String> reserved=new HashSet<>();
            for(ImportRow row:pending)if(!row.student().id.equals("0000-0000"))reserved.add(row.student().id);
            while(!pending.isEmpty()){
                Student s=pending.remove().student();if(s.id.equals("0000-0000")){
                    String year=String.valueOf(LocalDate.now().getYear());int n=1;String candidate;
                    do {candidate=year+"-"+String.format("%04d",n++);} while(school.linearById(candidate)!=null||reserved.contains(candidate));
                    s.id=candidate;
                }
                school.students.add(s);school.section(dest).studentIds.add(s.id);imported++;
            }
            school.log("Imported "+imported+" students into "+dest);saveAndRefresh();info("Imported "+imported+"; rejected "+bad+".");
        }catch(Exception e){error("CSV import failed: "+e.getMessage());}
    }
    private void exportCsv(){JFileChooser chooser=new JFileChooser();chooser.setSelectedFile(new java.io.File("roster.csv"));
        if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        try {school.exportCsv(chooser.getSelectedFile().toPath(),selectedRosterSection());info("CSV exported.");}
        catch(Exception e){error("Export failed: "+e.getMessage());}}
    private boolean dateValid(){try{if(LocalDate.parse(attendanceDate.getText().trim()).isAfter(LocalDate.now()))throw new IllegalArgumentException();return true;}
        catch(Exception e){error("Enter a real date (YYYY-MM-DD) that is not in the future.");return false;}}
    private void refreshAttendance(){if(attendanceModel==null||attendanceSection.getSelectedItem()==null)return;
        attendanceModel.setRowCount(0);if(!dateValidSilent())return;
        Section s=school.section((String)attendanceSection.getSelectedItem());if(s==null)return;
        for(String id:s.studentIds){Student student=school.linearById(id);if(student==null)continue;
            Attendance a=school.attendance(id,attendanceDate.getText().trim());attendanceModel.addRow(new Object[]{id,student.name(),a==null?"Unmarked":a.status,a==null?"":a.note});}}
    private boolean dateValidSilent(){try{return !LocalDate.parse(attendanceDate.getText().trim()).isAfter(LocalDate.now());}catch(Exception e){return false;}}
    private void markAttendance(){if(!dateValid())return;int r=attendanceTable.getSelectedRow();if(r<0){error("Select a student.");return;}
        String id=(String)attendanceModel.getValueAt(r,0),date=attendanceDate.getText().trim();
        JComboBox<String> status=new JComboBox<>(new String[]{"Present","Absent","Late"});JTextField note=new JTextField(25);
        Attendance old=school.attendance(id,date);if(old!=null){status.setSelectedItem(old.status);note.setText(old.note);}
        JPanel form=new JPanel(new GridLayout(2,2));form.add(new JLabel("Status"));form.add(status);form.add(new JLabel("Reason / note"));form.add(note);
        if(JOptionPane.showConfirmDialog(this,form,"Mark attendance",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        if(old==null)school.attendance.add(new Attendance(id,date,(String)status.getSelectedItem(),note.getText().trim()));
        else{old.status=(String)status.getSelectedItem();old.note=note.getText().trim();}
        school.log("Marked attendance for "+id);saveAndRefresh();}
    private void markAllPresent(){if(!dateValid())return;String name=(String)attendanceSection.getSelectedItem();if(name==null)return;
        Section section=school.section(name);if(section==null)return;
        for(String id:section.studentIds){Attendance a=school.attendance(id,attendanceDate.getText().trim());
            if(a==null)school.attendance.add(new Attendance(id,attendanceDate.getText().trim(),"Present",""));
            else {a.status="Present";a.note="";}}
        school.log("Marked "+name+" Present");saveAndRefresh();}
    private void refreshAssessments(){if(assessmentChoice==null)return;String selected=(String)assessmentChoice.getSelectedItem();assessmentChoice.removeAllItems();
        String section=(String)gradeSection.getSelectedItem();for(Assessment a:school.assessments)if(a.section.equals(section))assessmentChoice.addItem(a.name);
        if(selected!=null)assessmentChoice.setSelectedItem(selected);if(assessmentChoice.getSelectedIndex()<0&&assessmentChoice.getItemCount()>0)assessmentChoice.setSelectedIndex(0);refreshGrades();}
    private Assessment currentAssessment(){String section=(String)gradeSection.getSelectedItem(),name=(String)assessmentChoice.getSelectedItem();
        for(Assessment a:school.assessments)if(a.section.equals(section)&&a.name.equals(name))return a;return null;}
    private void newAssessment(){String section=(String)gradeSection.getSelectedItem();if(section==null){error("Create a section first.");return;}
        JTextField name=new JTextField(20),max=new JTextField("100",8);JPanel form=row(new JLabel("Name:"),name,new JLabel("Max score:"),max);
        if(JOptionPane.showConfirmDialog(this,form,"New assessment",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        try{String n=name.getText().trim();double m=Double.parseDouble(max.getText().trim());
            if(n.isBlank()||n.length()>60||!Double.isFinite(m)||m<=0)throw new IllegalArgumentException("Enter a name (max 60 characters) and positive max score.");
            for(Assessment a:school.assessments)if(a.section.equals(section)&&a.name.equalsIgnoreCase(n))throw new IllegalArgumentException("Assessment already exists.");
            school.assessments.add(new Assessment(n,section,m));school.log("Added assessment "+n);saveAndRefresh();assessmentChoice.setSelectedItem(n);
        }catch(Exception e){error(e.getMessage());}}
    private void deleteAssessment(){Assessment a=currentAssessment();if(a==null){error("Select an assessment.");return;}if(!confirm("Delete "+a.name+" and its scores?"))return;
        school.assessments.remove(a);school.grades.removeIf(g->g.section.equals(a.section)&&g.assessment.equals(a.name));school.log("Deleted assessment "+a.name);saveAndRefresh();}
    private void refreshGrades(){if(gradeModel==null)return;gradeModel.setRowCount(0);Assessment a=currentAssessment();if(a==null)return;
        Section section=school.section(a.section);if(section==null)return;
        for(String id:section.studentIds){Student s=school.linearById(id);if(s==null)continue;Grade g=school.grade(id,a.section,a.name);
            gradeModel.addRow(new Object[]{id,s.name(),g==null?"":g.score,a.max,g==null?"":g.remarks});}}
    private void showGradeSelection(){int r=gradeTable.getSelectedRow();Assessment a=currentAssessment();if(r<0||a==null)return;
        String id=(String)gradeModel.getValueAt(r,0);Grade g=school.grade(id,a.section,a.name);
        scoreField.setText(g==null?"":String.valueOf(g.score));remarksField.setText(g==null?"":g.remarks);
        gradeSummary.setText(school.gradeSummary(id,a.section));}
    private void saveGrade(){int r=gradeTable.getSelectedRow();Assessment a=currentAssessment();if(r<0||a==null){error("Select an assessment and student.");return;}
        try{double score=Double.parseDouble(scoreField.getText().trim());if(!Double.isFinite(score)||score<0||score>a.max)throw new IllegalArgumentException("Score must be between 0 and "+a.max);
            if(remarksField.getText().length()>300)throw new IllegalArgumentException("Remarks must be 300 characters or fewer.");
            String id=(String)gradeModel.getValueAt(r,0);Grade g=school.grade(id,a.section,a.name);
            if(g==null)school.grades.add(new Grade(id,a.name,a.section,score,remarksField.getText().trim()));else{g.score=score;g.remarks=remarksField.getText().trim();}
            school.log("Saved score for "+id);saveAndRefresh();gradeSummary.setText(school.gradeSummary(id,a.section));
        }catch(Exception e){error(e.getMessage());}}
    private void saveAndRefresh(){try{school.save();refreshAll();info("Saved successfully.");}catch(IOException e){error("Could not save changes: "+e.getMessage());}}
    private boolean confirm(String text){return JOptionPane.showConfirmDialog(this,text,"Confirm",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION;}
    private void info(String text){JOptionPane.showMessageDialog(this,text,"ClassRoster",JOptionPane.INFORMATION_MESSAGE);}
    private void error(String text){JOptionPane.showMessageDialog(this,text,"ClassRoster error",JOptionPane.ERROR_MESSAGE);}
    private void exit(){try{school.save();dispose();}catch(Exception e){error("Could not save before exit: "+e.getMessage());}}
    private static DocumentListener changed(Runnable action){return new DocumentListener(){public void insertUpdate(DocumentEvent e){action.run();}
        public void removeUpdate(DocumentEvent e){action.run();}public void changedUpdate(DocumentEvent e){action.run();}};}
}
