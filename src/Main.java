import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.lang.reflect.*;
import java.util.Arrays;
import java.util.Comparator;

public class Main {
    private static void check(boolean condition, String test) {
        if (!condition) throw new AssertionError(test);
    }

    private static String demo() {
        Dean dean = new Dean("E01", "Алексей Смирнов", "Прикладная информатика");
        ResearchAssociate researcher = new ResearchAssociate("E02", "Мария Соколова", "Анализ данных");
        Lecturer lecturer = new Lecturer("E03", "Анна Волкова", "Машинное обучение");
        Faculty faculty = new Faculty("Факультет компьютерных наук", dean);
        Institute institute = new Institute("Подразделение программной инженерии");

        dean.addInstitute(faculty, institute);
        dean.addResearchAssociate(institute, lecturer);
        dean.addResearchAssociate(institute, researcher);
        dean.addResearchAssociate(institute, dean);
        dean.addResearchAssociate(institute, researcher);
        Course course = lecturer.createCourse(institute, "Основы программной инженерии", 2);
        Project project = new Project("Анализ ЭЭГ");
        check(researcher.joinProject(project, "Исследователь"), "Добавление участника");
        check(lecturer.joinProject(project, "Научный консультант"), "Добавление консультанта");
        check(!researcher.joinProject(project, "Повтор"), "Повтор участия");

        Student first = new Student("S01", "Иван Орлов");
        Student second = new Student("S02", "Елена Морозова");
        Student third = new Student("S03", "Павел Козлов");
        EnrollmentResult a = first.enrollIn(course);
        EnrollmentResult b = first.enrollIn(course);
        EnrollmentResult c = second.enrollIn(course);
        EnrollmentResult d = third.enrollIn(course);

        check(a == EnrollmentResult.SUCCESS, "Первая запись");
        check(b == EnrollmentResult.ALREADY_ENROLLED, "Повторная запись");
        check(c == EnrollmentResult.SUCCESS, "Вторая запись");
        check(d == EnrollmentResult.NO_PLACES, "Переполнение курса");
        check(course.getEnrollments().size() == 2, "Количество записей");
        check(dean.viewStaff(institute).size() == 3, "Количество сотрудников");
        check(faculty.getInstitutes().size() == 1, "Структура факультета");
        check(institute.getCourses().size() == 1, "Курс подразделения");

        StringBuilder out = new StringBuilder();
        out.append("УНИВЕРСИТЕТСКАЯ ИНФОРМАЦИОННАЯ СИСТЕМА\n");
        out.append("Лабораторная работа № 10 — Пешкова И. А., группа 9\n\n");
        out.append("Факультет: ").append(faculty.getName()).append("\n");
        out.append("Декан: ").append(dean.getName()).append("\n");
        out.append("Подразделение: ").append(institute.getName()).append("\n");
        for (ResearchAssociate e : dean.viewStaff(institute)) {
            out.append("  ").append(e.getClass().getSimpleName()).append(": ")
                .append(e.getName()).append(" — ").append(e.getResearchArea()).append("\n");
        }
        out.append("\nКурс: ").append(course.getTitle()).append("\n");
        out.append("Преподаватель: ").append(course.getLecturer().getName()).append("\n");
        out.append("Запись ").append(first.getName()).append(": ").append(a).append("\n");
        out.append("Повторная запись: ").append(b).append("\n");
        out.append("Запись ").append(second.getName()).append(": ").append(c).append("\n");
        out.append("Запись ").append(third.getName()).append(": ").append(d).append("\n");
        out.append("Занято мест: ").append(course.getEnrollments().size()).append("/")
            .append(course.getCapacity()).append("\n");
        out.append("\nПроект: ").append(project.getTitle()).append("\n");
        for (Participation p : project.getParticipants()) {
            out.append("  ").append(p.getEmployee().getName()).append(" — ").append(p.getRole()).append("\n");
        }
        out.append("\nВсе проверки пройдены.\n");
        return out.toString();
    }

    private static String type(Type t) {
        return t.getTypeName().replace("java.lang.", "").replace("java.util.", "");
    }
    private static String visibility(int m) {
        return Modifier.isPublic(m) ? "+" : Modifier.isProtected(m) ? "#" : "-";
    }
    private static String parameters(Executable e) {
        return String.join(", ", Arrays.stream(e.getGenericParameterTypes())
            .map(Main::type).toList());
    }

    // Обратное проектирование: состав классов извлекается из фактически загруженных Java-классов.
    private static void exportUml() throws Exception {
        Class<?>[] classes = {Employee.class, ResearchAssociate.class, Lecturer.class,
            Dean.class, Faculty.class, Institute.class, Course.class, Student.class,
            Enrollment.class, Project.class, Participation.class, EnrollmentResult.class};
        StringBuilder s = new StringBuilder("@startuml\n");
        s.append("title Диаграмма классов после реинжиниринга\n");
        s.append("skinparam classAttributeIconSize 0\nhide empty members\n");
        for (Class<?> c : classes) {
            if (c.isEnum()) {
                s.append("enum ").append(c.getSimpleName()).append(" {\n");
                for (Object e : c.getEnumConstants()) s.append("  ").append(e).append("\n");
            } else {
                s.append(Modifier.isAbstract(c.getModifiers()) ? "abstract class " : "class ")
                    .append(c.getSimpleName()).append(" {\n");
                for (Field f : c.getDeclaredFields()) {
                    if (!f.isSynthetic()) s.append("  ").append(visibility(f.getModifiers())).append(f.getName())
                        .append(" : ").append(type(f.getGenericType())).append("\n");
                }
                for (Constructor<?> k : c.getDeclaredConstructors()) {
                    s.append("  ").append(visibility(k.getModifiers())).append(c.getSimpleName())
                        .append("(").append(parameters(k)).append(")\n");
                }
                Method[] methods = c.getDeclaredMethods();
                Arrays.sort(methods, Comparator.comparing(Method::getName));
                for (Method m : methods) {
                    if (!m.isSynthetic()) s.append("  ").append(visibility(m.getModifiers())).append(m.getName())
                        .append("(").append(parameters(m)).append(") : ").append(type(m.getGenericReturnType())).append("\n");
                }
            }
            s.append("}\n");
        }
        for (Class<?> c : classes) {
            Class<?> parent = c.getSuperclass();
            if (parent != null && Arrays.asList(classes).contains(parent)) {
                s.append(parent.getSimpleName()).append(" <|-- ").append(c.getSimpleName()).append("\n");
            }
        }
        // Кратности и смысл связей сохраняются из предметной модели.
        s.append("Faculty \"0..*\" --> \"1\" Dean : dean\n");
        s.append("Faculty \"0..*\" o-- \"0..*\" Institute : institutes\n");
        s.append("Institute \"0..*\" o-- \"0..*\" ResearchAssociate : staff\n");
        s.append("Institute \"0..*\" o-- \"0..*\" Course : courses\n");
        s.append("Course \"0..*\" --> \"1\" Lecturer : lecturer\n");
        s.append("Course \"1\" *-- \"0..*\" Enrollment : enrollments\n");
        s.append("Enrollment \"0..*\" --> \"1\" Student : student\n");
        s.append("Project \"1\" *-- \"0..*\" Participation : participants\n");
        s.append("Participation \"0..*\" --> \"1\" ResearchAssociate : employee\n");
        s.append("Student ..> Course : enrollIn\nCourse ..> EnrollmentResult\nStudent ..> EnrollmentResult\n");
        s.append("@enduml\n");
        Files.createDirectories(Path.of("uml"));
        Files.writeString(Path.of("uml/class-after.puml"), s.toString(), StandardCharsets.UTF_8);
        System.out.println("uml/class-after.puml generated");
    }

    private static void exportHtml(String output) throws Exception {
        String escaped = output.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        String html = "<!doctype html><html lang='ru'><meta charset='UTF-8'>"
            + "<title>Результат выполнения лабораторной работы</title>"
            + "<style>body{margin:0;padding:40px;background:#eef2f6;font-family:Arial,sans-serif}"
            + "main{max-width:1000px;margin:auto;padding:28px 34px;border:1px solid #bac5d0;background:white}"
            + "h1{font-size:21px;color:#153a58;margin:0 0 16px}pre{white-space:pre-wrap;"
            + "font:16px/1.45 monospace;color:#182a36;margin:0}</style>"
            + "<main><h1>Результат выполнения Main.java</h1><pre>" + escaped + "</pre></main></html>";
        Files.createDirectories(Path.of("images"));
        Files.writeString(Path.of("images/run-result.html"), html, StandardCharsets.UTF_8);
    }

    private static void exportPng(String output) throws Exception {
        String[] lines = output.split("\\R");
        int width = 1280, height = 145 + 29 * lines.length;
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(
            width, height, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = image.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
            java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new java.awt.Color(245, 248, 251)); g.fillRect(0, 0, width, height);
        g.setColor(java.awt.Color.WHITE); g.fillRect(35, 30, width - 70, height - 60);
        g.setColor(new java.awt.Color(22, 56, 83));
        g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 24));
        g.drawString("Результат выполнения Main.java", 62, 70);
        g.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 18));
        g.setColor(new java.awt.Color(31, 45, 59));
        int y = 110;
        for (String line : lines) { g.drawString(line, 62, y); y += 29; }
        g.dispose();
        Files.createDirectories(Path.of("images"));
        javax.imageio.ImageIO.write(image, "png", Path.of("images/run-result.png").toFile());
    }

    public static void main(String[] args) throws Exception {
        if (Arrays.asList(args).contains("--uml")) { exportUml(); return; }
        String result = demo();
        System.out.print(result);
        if (Arrays.asList(args).contains("--html")) { exportHtml(result); exportPng(result); }
    }
}

abstract class Employee {
    private final String id;
    private final String name;

    protected Employee(String id, String name) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
    }
    public String getId() { return id; }
    public String getName() { return name; }
}

class ResearchAssociate extends Employee {
    private final String researchArea;

    public ResearchAssociate(String id, String name, String researchArea) {
        super(id, name);
        this.researchArea = Objects.requireNonNull(researchArea);
    }
    public String getResearchArea() { return researchArea; }
    public boolean joinProject(Project project, String role) {
        return project.addParticipant(this, role);
    }
}

class Lecturer extends ResearchAssociate {
    public Lecturer(String id, String name, String researchArea) {
        super(id, name, researchArea);
    }
    public Course createCourse(Institute institute, String title, int capacity) {
        Course course = new Course(title, this, capacity);
        institute.addCourse(course);
        return course;
    }
}

class Dean extends Lecturer {
    public Dean(String id, String name, String researchArea) {
        super(id, name, researchArea);
    }
    public void addInstitute(Faculty faculty, Institute institute) {
        if (faculty.getDean() != this) {
            throw new IllegalArgumentException("Декан другого факультета");
        }
        faculty.addInstitute(institute);
    }
    public void addResearchAssociate(Institute institute, ResearchAssociate employee) {
        institute.addResearchAssociate(employee);
    }
    public List<ResearchAssociate> viewStaff(Institute institute) {
        return institute.getStaff();
    }
}

class Faculty {
    private final String name;
    private final Dean dean;
    private final List<Institute> institutes = new ArrayList<>();

    public Faculty(String name, Dean dean) {
        this.name = Objects.requireNonNull(name);
        this.dean = Objects.requireNonNull(dean);
    }
    public String getName() { return name; }
    public Dean getDean() { return dean; }
    public void addInstitute(Institute institute) {
        Objects.requireNonNull(institute);
        if (!institutes.contains(institute)) institutes.add(institute);
    }
    public List<Institute> getInstitutes() { return List.copyOf(institutes); }
}

class Institute {
    private final String name;
    private final List<ResearchAssociate> staff = new ArrayList<>();
    private final List<Course> courses = new ArrayList<>();

    public Institute(String name) { this.name = Objects.requireNonNull(name); }
    public String getName() { return name; }
    public void addResearchAssociate(ResearchAssociate employee) {
        Objects.requireNonNull(employee);
        if (staff.stream().noneMatch(e -> e.getId().equals(employee.getId()))) {
            staff.add(employee);
        }
    }
    public List<ResearchAssociate> getStaff() { return List.copyOf(staff); }
    public void addCourse(Course course) {
        Objects.requireNonNull(course);
        if (staff.stream().noneMatch(e -> e == course.getLecturer())) {
            throw new IllegalArgumentException("Преподаватель не работает в подразделении");
        }
        if (!courses.contains(course)) courses.add(course);
    }
    public List<Course> getCourses() { return List.copyOf(courses); }
}

class Student {
    private final String id;
    private final String name;
    public Student(String id, String name) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
    }
    public String getId() { return id; }
    public String getName() { return name; }
    public EnrollmentResult enrollIn(Course course) { return course.enroll(this); }
}

enum EnrollmentResult { SUCCESS, ALREADY_ENROLLED, NO_PLACES }

class Enrollment {
    private final Student student;
    public Enrollment(Student student) { this.student = Objects.requireNonNull(student); }
    public Student getStudent() { return student; }
}

class Course {
    private final String title;
    private final Lecturer lecturer;
    private final int capacity;
    private final List<Enrollment> enrollments = new ArrayList<>();

    public Course(String title, Lecturer lecturer, int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Число мест должно быть положительным");
        this.title = Objects.requireNonNull(title);
        this.lecturer = Objects.requireNonNull(lecturer);
        this.capacity = capacity;
    }
    public String getTitle() { return title; }
    public Lecturer getLecturer() { return lecturer; }
    public int getCapacity() { return capacity; }
    public List<Enrollment> getEnrollments() { return List.copyOf(enrollments); }

    private boolean hasEnrollment(Student student) {
        return enrollments.stream().anyMatch(e -> e.getStudent().getId().equals(student.getId()));
    }
    private boolean hasCapacity() { return enrollments.size() < capacity; }

    public EnrollmentResult enroll(Student student) {
        Objects.requireNonNull(student);
        if (hasEnrollment(student)) return EnrollmentResult.ALREADY_ENROLLED;
        if (!hasCapacity()) return EnrollmentResult.NO_PLACES;
        enrollments.add(new Enrollment(student));
        return EnrollmentResult.SUCCESS;
    }
}

class Participation {
    private final ResearchAssociate employee;
    private final String role;
    public Participation(ResearchAssociate employee, String role) {
        this.employee = Objects.requireNonNull(employee);
        this.role = Objects.requireNonNull(role);
    }
    public ResearchAssociate getEmployee() { return employee; }
    public String getRole() { return role; }
}

class Project {
    private final String title;
    private final List<Participation> participants = new ArrayList<>();
    public Project(String title) { this.title = Objects.requireNonNull(title); }
    public String getTitle() { return title; }
    public List<Participation> getParticipants() { return List.copyOf(participants); }
    public boolean addParticipant(ResearchAssociate employee, String role) {
        Objects.requireNonNull(employee);
        if (participants.stream().anyMatch(p -> p.getEmployee().getId().equals(employee.getId()))) return false;
        participants.add(new Participation(employee, role));
        return true;
    }
}

