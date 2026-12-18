package org.shirkoubian.exampleClasses;

import org.shirkoubian.mapper.MapIgnore;

import java.util.ArrayList;
import java.util.List;

public class Department {
    private int id;
    private DepartmentType type;
//    @MapIgnore
    private List<Student> students = new ArrayList<>();

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public DepartmentType getType() {
        return type;
    }

    public void setType(DepartmentType type) {
        this.type = type;
    }

    public List<Student> getStudents() {
        return students;
    }

    public void setStudents(List<Student> students) {
        this.students = students;
    }

    public void addStudent(Student student) {
        if (this.students == null){
            this.students = new ArrayList<>();
        }
        this.students.add(student);
    }

    @Override
    public String toString() {
        return "Department{" +
                "id=" + id +
                ", type=" + type +
                ", students=" + students +
                '}';
    }
}
