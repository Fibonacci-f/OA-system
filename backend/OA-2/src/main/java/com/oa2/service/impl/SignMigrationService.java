package com.oa2.service.impl;

import com.oa2.dao.EmpDao;
import com.oa2.dao.SignReadDao;
import com.oa2.pojo.Emp;
import com.oa2.pojo.Sign;
import com.oa2.repository.SignRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 将 MySQL（day.sign）中的历史签到记录迁移到 Elasticsearch（employee_sign_records 索引），
 * 使前端“签到记录”模块能查看到个人以前的全部记录。
 * 使用 MySQL 自增 id 作为 ES 文档 id，重复迁移不会产生重复数据（幂等）。
 */
@Service
public class SignMigrationService {

    @Autowired
    private SignReadDao signReadDao;

    @Autowired
    private EmpDao empDao;

    @Autowired
    private SignRepository signRepository;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public int migrateMysqlToEs() {
        List<Map<String, Object>> rows = signReadDao.selectAllSign();
        if (rows == null || rows.isEmpty()) {
            return 0;
        }

        List<Sign> toSave = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Sign s = new Sign();

            // 用 MySQL 自增 id 作为 ES 文档 id，保证幂等
            Object idObj = r.get("id");
            s.setId(idObj == null ? null : String.valueOf(idObj));

            Object sd = r.get("signDate");
            String signDate = sd == null ? null : sd.toString();
            s.setSignDate(signDate);

            Object num = r.get("number");
            int number = (num == null) ? 0 : ((Number) num).intValue();
            s.setNumber(number);

            Object state = r.get("state");
            s.setState(state == null ? "未签到" : state.toString());

            Object type = r.get("type");
            s.setType(type == null ? "a" : type.toString());

            Object addr = r.get("sign_address");
            s.setSign_address(addr == null ? null : addr.toString());

            // 补全姓名 / 部门（sign 历史表中无这两个字段）
            try {
                Emp emp = empDao.selectByEmpNumber(number);
                if (emp != null) {
                    s.setName(emp.getName());
                    s.setDept_name(emp.getDept_name());
                }
            } catch (Exception ignored) {
                // 单个员工查询失败不影响整体迁移
            }

            // 计算 timestamp 与 dateOnly，供前端按时间倒序与按日期分组
            s.setTimestamp(parseTimestamp(signDate));
            if (signDate != null && signDate.length() >= 10) {
                s.setDateOnly(signDate.substring(0, 10));
            }

            toSave.add(s);
        }

        signRepository.saveAll(toSave);
        return toSave.size();
    }

    // MySQL 中 signDate 形如 '2023-06-05 08:30:00:00'（末尾多 :ss），取前 19 位解析
    private long parseTimestamp(String signDate) {
        if (signDate == null || signDate.isEmpty()) {
            return 0L;
        }
        try {
            String normalized = signDate.length() > 19 ? signDate.substring(0, 19) : signDate;
            LocalDateTime ldt = LocalDateTime.parse(normalized, FMT);
            return ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        } catch (Exception e) {
            return 0L;
        }
    }
}
