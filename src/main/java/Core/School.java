package Core;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** In-memory school records, course algorithms, and local file storage. */
public class School implements Serializable {
    private static final long serialVersionUID = 1L;
    public final ArrayList<Student> students = new ArrayList<>();
    public final ArrayList<Section> sections = new ArrayList<>();
    public final ArrayList<Attendance> attendance = new ArrayList<>();
    public final ArrayList<Assessment> assessments = new ArrayList<>();
    public final ArrayList<Grade> grades = new ArrayList<>();
    public final Stack<Activity> activities = new Stack<>();
    private byte[] salt, passwordHash;
    private static final Path FILE = Path.of("data", "classroster.dat");

    public static class Student implements Serializable {
        private static final long serialVersionUID = 1L;
        public String id, first, middle, last, email, phone, address, birth, guardian, guardianPhone, notes;
        public Student(String id, String first, String middle, String last, String email, String phone,
                       String address, String birth, String guardian, String guardianPhone, String notes) {
            this.id=id; this.first=first; this.middle=middle; this.last=last; this.email=email;
            this.phone=phone; this.address=address; this.birth=birth; this.guardian=guardian;
            this.guardianPhone=guardianPhone; this.notes=notes;
        }
        public String name() { return last + ", " + first + (middle.isBlank() ? "" : " " + middle); }
    }
    public static class Section implements Serializable {
        private static final long serialVersionUID = 1L;
        public String name;
        public final LinkedList<String> studentIds = new LinkedList<>();
        public Section(String name) { this.name=name; }
    }
    public static class Attendance implements Serializable {
        private static final long serialVersionUID = 1L;
        public String studentId, date, status, note;
        public Attendance(String id, String date, String status, String note) {
            this.studentId=id; this.date=date; this.status=status; this.note=note;
        }
    }
    public static class Assessment implements Serializable {
        private static final long serialVersionUID = 1L;
        public String name, section;
        public double max;
        public Assessment(String name, String section, double max) {
            this.name=name; this.section=section; this.max=max;
        }
    }
    public static class Grade implements Serializable {
        private static final long serialVersionUID = 1L;
        public String studentId, assessment, section, remarks;
        public double score;
        public Grade(String id, String assessment, String section, double score, String remarks) {
            this.studentId=id; this.assessment=assessment; this.section=section; this.score=score; this.remarks=remarks;
        }
    }
    public static class Activity implements Serializable {
        private static final long serialVersionUID = 1L;
        public String when, message;
        public Activity(String message) { this.when=LocalDateTime.now().toString().replace('T',' '); this.message=message; }
    }
    public record ImportRow(int line, Student student, String error) { public boolean valid() { return error==null; } }

    public static School load() throws IOException, ClassNotFoundException {
        if (!Files.exists(FILE)) return new School();
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(FILE))) {
            return (School) in.readObject();
        }
    }
    public void save() throws IOException {
        Files.createDirectories(FILE.getParent());
        Path tmp = FILE.resolveSibling("classroster.tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(tmp))) { out.writeObject(this); }
        try { Files.move(tmp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
        catch (AtomicMoveNotSupportedException e) { Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING); }
    }
    public boolean hasPassword() { return passwordHash != null; }
    public void setPassword(char[] password) throws Exception {
        if (password.length < 6) throw new IllegalArgumentException("Password must have at least 6 characters.");
        salt = new byte[16]; new SecureRandom().nextBytes(salt);
        passwordHash = hash(password, salt);
    }
    public boolean login(String username, char[] password) throws Exception {
        return "teacher".equals(username.trim()) && hasPassword()
                && java.security.MessageDigest.isEqual(passwordHash, hash(password, salt));
    }
    private static byte[] hash(char[] pass, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(pass, salt, 120_000, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }
    public void log(String action) { activities.push(new Activity(action)); if (activities.size()>100) activities.remove(0); }
    public Student linearById(String id) {
        for (Student s: students) if (s.id.equalsIgnoreCase(id)) return s;
        return null;
    }
    public ArrayList<Student> linearSearch(String query, String section) {
        ArrayList<Student> result = new ArrayList<>();
        String q=query.toLowerCase(Locale.ROOT).trim();
        for (Student s: students) {
            if ((section==null || section.equals(sectionOf(s.id))) &&
                (s.id.toLowerCase(Locale.ROOT).contains(q) || s.name().toLowerCase(Locale.ROOT).contains(q))) result.add(s);
        }
        return result;
    }
    public String sectionOf(String id) {
        for (Section section: sections) if (section.studentIds.contains(id)) return section.name;
        return "";
    }
    public Section section(String name) {
        for (Section s: sections) if (s.name.equals(name)) return s;
        return null;
    }
    public String nextId() {
        String year = String.valueOf(LocalDate.now().getYear()); int n=1;
        while (linearById(year + "-" + String.format("%04d", n)) != null) n++;
        return year + "-" + String.format("%04d", n);
    }
    public void assign(String id, String destination) {
        for (Section s: sections) s.studentIds.remove(id);
        if (destination!=null && !destination.isBlank()) section(destination).studentIds.add(id);
    }
    public void removeStudent(String id) {
        students.removeIf(s -> s.id.equals(id));
        for (Section s: sections) s.studentIds.remove(id);
        attendance.removeIf(a -> a.studentId.equals(id));
        grades.removeIf(g -> g.studentId.equals(id));
        log("Deleted student " + id);
    }
    public int recursiveSectionCount(Section s) { return count(s.studentIds.iterator()); }
    private int count(Iterator<String> ids) { return ids.hasNext() ? (ids.next()!=null ? 1:0) + count(ids) : 0; }
    public ArrayList<Student> bubbleByName(List<Student> source) {
        ArrayList<Student> list=new ArrayList<>(source);
        for (int end=list.size()-1;end>0;end--) for (int i=0;i<end;i++)
            if (list.get(i).name().compareToIgnoreCase(list.get(i+1).name())>0) Collections.swap(list,i,i+1);
        return list;
    }
    public ArrayList<Student> selectionById(List<Student> source) {
        ArrayList<Student> list=new ArrayList<>(source);
        for (int i=0;i<list.size();i++) {
            int min=i;
            for (int j=i+1;j<list.size();j++) if (list.get(j).id.compareToIgnoreCase(list.get(min).id)<0) min=j;
            Collections.swap(list,i,min);
        }
        return list;
    }
    public Student binaryById(String id) {
        ArrayList<Student> sorted=selectionById(students);
        int low=0, high=sorted.size()-1;
        while (low<=high) {
            int mid=(low+high)>>>1, cmp=sorted.get(mid).id.compareToIgnoreCase(id);
            if (cmp==0) return sorted.get(mid);
            if (cmp<0) low=mid+1; else high=mid-1;
        }
        return null;
    }
    public Attendance attendance(String id, String date) {
        for (Attendance a: attendance) if (a.studentId.equals(id) && a.date.equals(date)) return a;
        return null;
    }
    public Grade grade(String id, String section, String assessment) {
        for (Grade g: grades) if (g.studentId.equals(id) && g.section.equals(section) && g.assessment.equals(assessment)) return g;
        return null;
    }
    public String gradeSummary(String id, String section) {
        double earned=0, possible=0;
        for (Assessment a: assessments) if (a.section.equals(section)) {
            Grade g=grade(id,section,a.name);
            if (g!=null) { earned+=g.score; possible+=a.max; }
        }
        if (possible==0) return "No scores yet";
        double average=earned/possible*100;
        String letter=average>=90?"A":average>=80?"B":average>=70?"C":average>=60?"D":"F";
        return String.format(Locale.US,"Total %.2f / %.2f  |  Average %.1f%%  |  Grade %s",earned,possible,average,letter);
    }
    public static void validateStudent(Student s) {
        if (!s.id.matches("\\d{4}-\\d{4}")) throw new IllegalArgumentException("Student ID must use YYYY-####.");
        for (String name: new String[]{s.first,s.last}) if (!name.matches("[\\p{L}][\\p{L} '\\-]{0,49}"))
            throw new IllegalArgumentException("First and last name must be 1–50 letters, spaces, apostrophes, or hyphens.");
        if (!s.middle.isBlank() && !s.middle.matches("[\\p{L}][\\p{L} '\\-]{0,49}"))
            throw new IllegalArgumentException("Middle name is invalid.");
        if (!s.guardian.isBlank() && !s.guardian.matches("[\\p{L}][\\p{L} '\\-]{0,49}"))
            throw new IllegalArgumentException("Guardian name is invalid.");
        if (!s.email.isBlank() && !s.email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new IllegalArgumentException("Email is invalid.");
        for (String phone: new String[]{s.phone,s.guardianPhone}) if (!phone.isBlank() && !phone.matches("\\(\\d{3}\\) \\d{3}-\\d{4}"))
            throw new IllegalArgumentException("Phone must use (###) ###-####.");
        if (s.address.length()>200 || s.notes.length()>500) throw new IllegalArgumentException("Address or notes exceed the character limit.");
        if (!s.birth.isBlank()) {
            try { if (!LocalDate.parse(s.birth).isBefore(LocalDate.now())) throw new IllegalArgumentException("Birth date must be in the past."); }
            catch (java.time.format.DateTimeParseException e) { throw new IllegalArgumentException("Birth date must use YYYY-MM-DD."); }
        }
    }
    public static List<String> csvFields(String line) {
        ArrayList<String> fields=new ArrayList<>(); StringBuilder field=new StringBuilder(); boolean quoted=false;
        for (int i=0;i<line.length();i++) {
            char c=line.charAt(i);
            if (c=='"') { if (quoted && i+1<line.length() && line.charAt(i+1)=='"') { field.append('"'); i++; } else quoted=!quoted; }
            else if (c==',' && !quoted) { fields.add(field.toString().trim()); field.setLength(0); }
            else field.append(c);
        }
        if (quoted) throw new IllegalArgumentException("Unclosed quoted field.");
        fields.add(field.toString().trim()); return fields;
    }
    public List<ImportRow> previewCsv(Path file) throws IOException {
        List<String> lines=Files.readAllLines(file,StandardCharsets.UTF_8);
        if (lines.isEmpty()) throw new IllegalArgumentException("CSV file is empty.");
        List<String> headers=csvFields(lines.get(0).replace("\uFEFF",""));
        for (String required: new String[]{"first_name","last_name"}) if (!headers.contains(required))
            throw new IllegalArgumentException("CSV needs first_name and last_name columns.");
        Set<String> ids=new HashSet<>(); List<ImportRow> rows=new ArrayList<>();
        for (int i=1;i<lines.size();i++) {
            if (lines.get(i).isBlank()) continue;
            try {
                List<String> cells=csvFields(lines.get(i));
                String id=cell(headers,cells,"student_id"), first=cell(headers,cells,"first_name"), last=cell(headers,cells,"last_name");
                Student s=new Student(id.isBlank()?"0000-0000":id,first,cell(headers,cells,"middle_name"),last,
                        cell(headers,cells,"email"),"","","","","","");
                validateStudent(s);
                if (!id.isBlank() && (linearById(id)!=null || !ids.add(id.toLowerCase(Locale.ROOT))))
                    throw new IllegalArgumentException("Duplicate student ID " + id);
                rows.add(new ImportRow(i+1,s,null));
            } catch (Exception e) { rows.add(new ImportRow(i+1,null,e.getMessage())); }
        }
        return rows;
    }
    private static String cell(List<String> headers,List<String> cells,String name) {
        int i=headers.indexOf(name); return i<0||i>=cells.size()?"":cells.get(i).trim();
    }
    private static String csv(String s) { return "\""+s.replace("\"","\"\"")+"\""; }
    public void exportCsv(Path file, String sectionName) throws IOException {
        try (BufferedWriter out=Files.newBufferedWriter(file,StandardCharsets.UTF_8)) {
            out.write("student_id,first_name,middle_name,last_name,email,section\n");
            for (Student s: students) if (sectionName==null||sectionName.equals(sectionOf(s.id))) {
                out.write(String.join(",",csv(s.id),csv(s.first),csv(s.middle),csv(s.last),csv(s.email),csv(sectionOf(s.id))));
                out.newLine();
            }
        }
    }
}
