package com.oa2.service.impl;

import com.oa2.pojo.Emp;
import com.oa2.pojo.Sign;
import com.oa2.repository.SignRepository;
import com.oa2.service.SignService;
import com.oa2.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class SignServiceImpl implements SignService {

    @Autowired
    private SignRepository signRepository;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public RESP sign(Sign sign, HttpSession session) {
        Emp emp = (Emp) session.getAttribute("emp");
        if (emp == null) {
            return RESP.error("未登录");
        }

        Sign record = (sign != null) ? sign : new Sign();

        // 防重复：同一员工同一天、同一类型（上班/下班）只能签到一次
        String today = LocalDateTime.now().format(DATE_FMT);
        String effectiveType = (record.getType() == null || record.getType().isEmpty())
                ? "上班签到" : record.getType();
        List<Sign> todayList = signRepository.findByNumberAndDateOnlyAndType(
                emp.getNumber(), today, effectiveType);
        if (todayList != null && !todayList.isEmpty()) {
            return RESP.error("今日该类型已签到");
        }
        // 以登录用户身份为准，避免前端篡改
        record.setId(UUID.randomUUID().toString());
        record.setNumber(emp.getNumber());
        record.setName(emp.getName());
        record.setDept_name(emp.getDept_name());

        LocalDateTime now = LocalDateTime.now();
        record.setSignDate(now.format(FMT));
        record.setDateOnly(now.format(DATE_FMT));
        record.setTimestamp(System.currentTimeMillis());

        if (record.getState() == null || record.getState().isEmpty()) {
            record.setState("正常");
        }
        if (record.getType() == null || record.getType().isEmpty()) {
            record.setType("上班签到");
        }

        signRepository.save(record);
        return RESP.ok("签到成功");
    }

    @Override
    public RESP getRecords(int number) {
        List<Sign> list = signRepository.findByNumberOrderByTimestampDesc(number);
        return RESP.ok(list);
    }
}
