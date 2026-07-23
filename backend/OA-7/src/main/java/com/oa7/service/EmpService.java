package com.oa7.service;

import com.oa7.pojo.Emp;
import com.oa7.util.RESP;


/**
 * @name: chenle
 * @Date: 2021/12/3 14:44
 * @Author: IAO
 * @Description: ...
 */
public interface EmpService {

    RESP listEmployees(int currentPage, int pageSize);

    RESP getDepartments();

    RESP getDuties();

    RESP addEmp(Emp emp);

    RESP updateEmp(Emp emp, int currentPage, int pageSize);

    RESP deleteEmp(int number);
}
