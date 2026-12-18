package org.shirkoubian;

import org.shirkoubian.mapper.exampleClasses.Department;
import org.shirkoubian.mapper.exampleClasses.DepartmentType;
import org.shirkoubian.mapper.exampleClasses.Student;
import org.shirkoubian.mapper.defaultConverters.MapToObjectConverter;
import org.shirkoubian.mapper.defaultConverters.ObjectToMapConverter;

import java.util.*;


public class DemoApp {


    public static void main(String[] args) {

        /*
        * this part is for making map out of java objects
        * */
        Student student = new Student();
        student.setId(1);
        student.setName("Kevin");
        student.setNationalCode("0012439543");

        Student student2 = new Student();
        student2.setId(2);
        student2.setName("Ali");
        student2.setNationalCode("0015697896");

        Department department = new Department();
        department.setId(1);
        department.setType(DepartmentType.CIVIL);
        department.addStudent(student);

        Department department2 = new Department();
        department2.setId(2);
        department2.setType(DepartmentType.COMPUTER_SCIENCE);
        department2.addStudent(student2);

        List<Department> departmentList = new ArrayList<>();
        departmentList.add(department);
        departmentList.add(department2);


        System.out.println("department list: " + ObjectToMapConverter.convert(departmentList));



        /*
         * this part is for making objects out of maps
         * */
        Map<String, Object> departmentMap = new LinkedHashMap<String, Object>();

        departmentMap.put("id", 1);
        departmentMap.put("type", "CIVIL");

        Map<String, Object> studentMap = new LinkedHashMap<String, Object>();

        studentMap.put("id", 10);
        studentMap.put("نام", "Mousa");
        studentMap.put("nationalCode", "0012439543");

        departmentMap.put(
                "students",
                Arrays.asList(studentMap)
        );

        Department department3 = MapToObjectConverter.convert(departmentMap, Department.class);

        System.out.println(department3.getType());
        System.out.println(department3.getStudents().toString());
    }
}
