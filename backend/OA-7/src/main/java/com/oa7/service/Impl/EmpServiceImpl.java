package com.oa7.service.Impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.oa7.dao.EmpDao;
import com.oa7.pojo.Emp;
import com.oa7.service.EmpService;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 员工管理（管理员端）
 */
@Service
public class EmpServiceImpl implements EmpService {

    @Autowired
    private EmpDao empDao;

    @Override
    public RESP listEmployees(int currentPage, int pageSize) {
        PageHelper.startPage(currentPage, pageSize);
        List<Emp> list = empDao.selectByPageHelper();
        PageInfo<Emp> pageInfo = new PageInfo<>(list);
        return RESP.ok(pageInfo.getList(), pageInfo.getPageNum(), (int) pageInfo.getTotal());
    }

    @Override
    public RESP getDepartments() {
        return RESP.ok(empDao.getDeptData());
    }

    @Override
    public RESP getDuties() {
        return RESP.ok(empDao.getDutyData());
    }

    @Override
    public RESP addEmp(Emp emp) {
        empDao.addEmp(emp);
        return RESP.ok("true");
    }

    @Override
    public RESP updateEmp(Emp emp, int currentPage, int pageSize) {
        empDao.updateEmp(emp);
        return listEmployees(currentPage, pageSize);
    }

    @Override
    public RESP deleteEmp(int number) {
        Emp emp = new Emp();
        emp.setNumber(number);
        empDao.deleteEmpSignByNumber(emp);
        empDao.deleteEmp(emp);
        return RESP.ok("true");
    }
}
