package com.oa2.service;

import com.oa2.pojo.Sign;
import com.oa2.util.RESP;

import javax.servlet.http.HttpSession;

public interface SignService {

    /**
     * 员工签到
     * @param sign  签到信息（地址等可选字段由前端传入，工号/姓名/部门以登录信息为准）
     * @param session
     * @return
     */
    RESP sign(Sign sign, HttpSession session);

    /**
     * 查询某员工的签到记录（按时间倒序）
     * @param number 员工编号
     * @return
     */
    RESP getRecords(int number);
}
