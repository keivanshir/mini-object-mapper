package org.shirkoubian.mapper.exampleClasses;

import org.shirkoubian.mapper.annotations.MapName;

public class Student {
    private int id;
    @MapName(name = "نام")
    private String name;
    private String nationalCode;
    private Department department;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getNationalCode() {
        return nationalCode;
    }

    public void setNationalCode(String nationalCode) {
        this.nationalCode = nationalCode;
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        this.department = department;
    }

    @Override
    public String toString() {
        return "Student{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", nationalCode='" + nationalCode + '\'' +
                ", department=" + department +
                '}';
    }
}
