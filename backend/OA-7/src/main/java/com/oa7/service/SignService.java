package com.oa7.service;

import com.oa7.util.RESP;

public interface SignService {

    RESP unsignedList(int currentPage, int pageSize);

    RESP todayUnsignedList(int currentPage, int pageSize);

    RESP signedList(int currentPage, int pageSize);

    RESP todaySignedList(int currentPage, int pageSize);

    RESP approve(String id);

    RESP statisticsChart();

    RESP dailyStatistics(int currentPage, int pageSize);

    RESP dailyDetails(String date);

    /** 后台数据面板统计：员工数量 / 部门数量 / 当日签到人次（仅签到、每工号一次） */
    RESP dashboardStats();
}
