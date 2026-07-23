package com.oa7.service.Impl;

import com.oa7.dao.EmpDao;
import com.oa7.dao.DeptDao;
import com.oa7.dao.SignDao;
import com.oa7.pojo.Emp;
import com.oa7.pojo.Sign;
import com.oa7.repository.SignElasticsearchRepository;
import com.oa7.service.SignService;
import com.oa7.util.DU;
import com.oa7.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 管理员端 - 考勤管理服务（数据来自 Elasticsearch 索引 employee_sign_records）
 *
 * 说明：
 * 1. OA-2（员工服务）把实际签到记录写入 ES；OA-7 的 AutoCreateSign 只写 MySQL 占位任务，
 *    再经 OA-2 迁移到 ES，因此 ES 中常常缺少当天的“未签到”占位记录。
 * 2. 本实现以 MySQL 员工总数为基准：未签到人数 = 员工总数 - 已签到人数，
 *    不再依赖 ES 中是否存在 state='未签到' 的占位文档，从而保证统计/详情数字与员工人数对齐。
 * 3. 今日未签到列表动态生成；补签时既支持更新已有的 ES 文档，也支持按确定性 ID 新建签到记录。
 */
@Service
public class SignServiceElasticsearchImpl implements SignService {

    @Autowired
    private SignElasticsearchRepository signRepository;

    @Autowired
    private EmpDao empDao;

    @Autowired
    private DeptDao deptDao;

    @Autowired
    private SignDao signDao;

    // ------------------- 列表查询 -------------------

    @Override
    public RESP unsignedList(int currentPage, int pageSize) {
        // 默认与“今日未签到”保持一致，动态生成（ES 里通常没有完整的未签到占位记录）
        return todayUnsignedList(currentPage, pageSize);
    }

    @Override
    public RESP todayUnsignedList(int currentPage, int pageSize) {
        String today = DU.getNowSortString();
        List<Sign> list = buildTodayUnsignedRecords(today);
        return RESP.ok(subList(list, currentPage, pageSize), currentPage, list.size());
    }

    @Override
    public RESP todaySignedList(int currentPage, int pageSize) {
        String today = DU.getNowSortString();
        List<Sign> all = mergeSigned(signDao.selectSignedByDayWithJoin(today),
                signRepository.findByStateAndDateOnly("已签到", today));
        return RESP.ok(subList(all, currentPage, pageSize), currentPage, all.size());
    }

    @Override
    public RESP signedList(int currentPage, int pageSize) {
        // 合并 MySQL（旧记录）与 ES（新记录）中的全部已签到数据
        List<Sign> all = mergeSigned(signDao.selectAllSignedWithJoin(),
                signRepository.findByState("已签到"));
        return RESP.ok(subList(all, currentPage, pageSize), currentPage, all.size());
    }

    // ------------------- 补签 -------------------

    @Override
    public RESP approve(String id) {
        Optional<Sign> opt = signRepository.findById(id);
        if (opt.isPresent()) {
            // ES 中已存在该文档（来自迁移的 MySQL 占位记录或已有签到记录），直接更新
            Sign s = opt.get();
            s.setState("已签到");
            s.setSignDate(DU.getNowString());
            s.setTimestamp(System.currentTimeMillis());
            signRepository.save(s);
            return RESP.ok("true");
        }

        // 动态生成的未签到记录 ID 格式：number_dateOnly_type
        String[] parts = id.split("_");
        if (parts.length == 3) {
            try {
                int number = Integer.parseInt(parts[0]);
                String dateOnly = parts[1];
                String type = parts[2];
                Emp emp = empDao.selectByEmpNumber(number);
                if (emp == null) {
                    return RESP.error("员工不存在");
                }
                Sign s = buildSignRecord(id, number, emp.getName(), emp.getDept_name(),
                        type, dateOnly, "已签到", System.currentTimeMillis());
                signRepository.save(s);
                return RESP.ok("true");
            } catch (NumberFormatException e) {
                return RESP.error("记录 ID 格式错误");
            }
        }
        return RESP.error("未找到该签到记录");
    }

    // ------------------- 统计 -------------------

    @Override
    public RESP statisticsChart() {
        int totalEmployees = empDao.countUser();
        List<String> dates = distinctDates();
        List<String> recent = dates.size() > 5 ? dates.subList(0, 5) : dates;
        List<Integer> signed = new ArrayList<>();
        List<Integer> unsigned = new ArrayList<>();
        List<Integer> total = new ArrayList<>();
        for (String day : recent) {
            int s = (int) signRepository.countByStateAndDateOnlyAndType("已签到", day, "a");
            signed.add(s);
            unsigned.add(totalEmployees - s);
            total.add(totalEmployees);
        }
        return RESP.ok(recent, signed, unsigned, total);
    }

    @Override
    public RESP dailyStatistics(int currentPage, int pageSize) {
        int totalEmployees = empDao.countUser();
        List<String> dates = distinctDates();
        int total = dates.size();
        List<String> pageDates = subList(dates, currentPage, pageSize);
        List<Map<String, Object>> result = new ArrayList<>();
        for (String day : pageDates) {
            Map<String, Object> m = new HashMap<>();
            m.put("date", day);
            m.put("yc", (int) signRepository.countByStateAndDateOnlyAndType("已签到", day, "a"));
            m.put("nc", totalEmployees - (int) signRepository.countByStateAndDateOnlyAndType("已签到", day, "a"));
            result.add(m);
        }
        return RESP.ok(result, currentPage, total);
    }

    @Override
    public RESP dailyDetails(String date) {
        int totalEmployees = empDao.countUser();
        int morningSigned = (int) signRepository.countByStateAndDateOnlyAndType("已签到", date, "a");
        int eveningSigned = (int) signRepository.countByStateAndDateOnlyAndType("已签到", date, "p");
        Map<String, Object> m = new HashMap<>();
        m.put("morningSignedCount", morningSigned);
        m.put("morningUnsignedCount", totalEmployees - morningSigned);
        m.put("eveningSignedCount", eveningSigned);
        m.put("eveningUnsignedCount", totalEmployees - eveningSigned);
        m.put("totalSignedCount", morningSigned + eveningSigned);
        m.put("totalUnsignedCount", (totalEmployees - morningSigned) + (totalEmployees - eveningSigned));
        return RESP.ok(m);
    }

    @Override
    public RESP dashboardStats() {
        int empCount = empDao.countUser();
        int deptCount = deptDao.countDept();
        String today = DU.getNowSortString();
        List<Sign> todaySigns = signRepository.findByStateAndDateOnlyAndType("已签到", today, "a");
        Set<Integer> numbers = new HashSet<>();
        if (todaySigns != null) {
            for (Sign s : todaySigns) {
                numbers.add(s.getNumber());
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("empCount", empCount);
        result.put("deptCount", deptCount);
        result.put("todaySignInCount", numbers.size());
        return RESP.ok(result);
    }

    // ------------------- 私有辅助方法 -------------------

    /**
     * 合并 MySQL（旧签到）与 ES（新签到）的已签到记录：
     * 1. 为 MySQL 记录补全 dateOnly / timestamp，并生成合成 ID（避免与 ES 的 String ID 冲突）；
     * 2. 按 (number, type, dateOnly) 去重，冲突时 ES 记录优先（ES 为权威新数据）；
     * 3. 按时间倒序排序。
     */
    private List<Sign> mergeSigned(List<Sign> mysqlList, List<Sign> esList) {
        Map<String, Sign> map = new LinkedHashMap<>();
        if (mysqlList != null) {
            for (Sign s : mysqlList) {
                enrichMysqlSign(s);
                map.putIfAbsent(signKey(s), s);
            }
        }
        if (esList != null) {
            for (Sign s : esList) {
                map.put(signKey(s), s); // 冲突时覆盖为 ES 记录
            }
        }
        List<Sign> result = new ArrayList<>(map.values());
        result.sort(this::compareSignDesc);
        return result;
    }

    private void enrichMysqlSign(Sign s) {
        String sd = s.getSignDate();
        String dateOnly = (sd != null && sd.length() >= 10) ? sd.substring(0, 10) : (sd == null ? "" : sd);
        s.setDateOnly(dateOnly);
        s.setTimestamp(parseToMillis(sd));
        s.setId("mysql_" + s.getNumber() + "_" + dateOnly + "_" + (s.getType() == null ? "" : s.getType()));
        s.setTag(0);
    }

    private String signKey(Sign s) {
        String dateOnly = s.getDateOnly();
        if (dateOnly == null || dateOnly.isEmpty()) {
            dateOnly = (s.getSignDate() != null && s.getSignDate().length() >= 10)
                    ? s.getSignDate().substring(0, 10) : "";
        }
        return s.getNumber() + "_" + (s.getType() == null ? "" : s.getType()) + "_" + dateOnly;
    }

    private long parseToMillis(String s) {
        if (s == null || s.isEmpty()) return 0L;
        try {
            return DU.parseDate(s).getTime();
        } catch (Exception e) {
            return 0L;
        }
    }

    /**
     * 动态生成今日未签到记录：遍历所有员工，若某员工今天某类型（a/p）没有已签到记录，则生成一条未签到记录。
     */
    private List<Sign> buildTodayUnsignedRecords(String today) {
        List<Emp> employees = empDao.selectByPageHelper();
        List<Sign> signedAM = signRepository.findByStateAndDateOnlyAndType("已签到", today, "a");
        List<Sign> signedPM = signRepository.findByStateAndDateOnlyAndType("已签到", today, "p");

        Set<Integer> signedAMSet = new HashSet<>();
        for (Sign s : signedAM) signedAMSet.add(s.getNumber());
        Set<Integer> signedPMSet = new HashSet<>();
        for (Sign s : signedPM) signedPMSet.add(s.getNumber());

        List<Sign> result = new ArrayList<>();
        for (Emp emp : employees) {
            int number = emp.getNumber();
            if (!signedAMSet.contains(number)) {
                result.add(buildUnsignedRecord(number, emp.getName(), emp.getDept_name(), "a", today));
            }
            if (!signedPMSet.contains(number)) {
                result.add(buildUnsignedRecord(number, emp.getName(), emp.getDept_name(), "p", today));
            }
        }
        result.sort((a, b) -> {
            int cmp = Integer.compare(a.getNumber(), b.getNumber());
            if (cmp != 0) return cmp;
            return a.getType().compareTo(b.getType());
        });
        return result;
    }

    private Sign buildUnsignedRecord(int number, String name, String deptName, String type, String dateOnly) {
        String id = number + "_" + dateOnly + "_" + type;
        return buildSignRecord(id, number, name, deptName, type, dateOnly, "未签到", 0L);
    }

    private Sign buildSignRecord(String id, int number, String name, String deptName,
                                 String type, String dateOnly, String state, long timestamp) {
        Sign s = new Sign();
        s.setId(id);
        s.setNumber(number);
        s.setName(name);
        s.setDept_name(deptName);
        s.setType(type);
        s.setState(state);
        s.setSignDate("a".equals(type) ? DU.getNowAM() : DU.getNowPM());
        s.setDateOnly(dateOnly);
        s.setTimestamp(timestamp);
        s.setTag("未签到".equals(state) ? 1 : 0);
        return s;
    }

    private List<String> distinctDates() {
        Set<String> set = new LinkedHashSet<>();
        for (Sign s : signRepository.findAll()) {
            if (s.getDateOnly() != null && !s.getDateOnly().isEmpty()) {
                set.add(s.getDateOnly());
            }
        }
        List<String> dates = new ArrayList<>(set);
        dates.sort((a, b) -> b.compareTo(a)); // yyyy-MM-dd 字符串可直接字典序比较
        return dates;
    }

    private int compareTimestampDesc(Sign a, Sign b) {
        Long ta = a.getTimestamp() == null ? 0L : a.getTimestamp();
        Long tb = b.getTimestamp() == null ? 0L : b.getTimestamp();
        return Long.compare(tb, ta);
    }

    private int compareSignDesc(Sign a, Sign b) {
        Long ta = a.getTimestamp() == null ? 0L : a.getTimestamp();
        Long tb = b.getTimestamp() == null ? 0L : b.getTimestamp();
        if (!ta.equals(tb)) {
            return Long.compare(tb, ta);
        }
        String sa = a.getSignDate() == null ? "" : a.getSignDate();
        String sb = b.getSignDate() == null ? "" : b.getSignDate();
        return sb.compareTo(sa);
    }

    private <T> List<T> subList(List<T> list, int currentPage, int pageSize) {
        int from = Math.max(0, (currentPage - 1) * pageSize);
        if (from >= list.size()) {
            return Collections.emptyList();
        }
        int to = Math.min(list.size(), from + pageSize);
        return list.subList(from, to);
    }
}
