package com.oa2.controller;

import com.oa2.pojo.Emp;
import com.oa2.pojo.Leave;
import com.oa2.dao.LeaveDao;
import com.oa2.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpSession;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

/**
 * 员工端 - 请假申请
 */
@RestController
@RequestMapping("/leave")
public class LeaveController {

    @Autowired
    private LeaveDao leaveDao;

    @Value("${upload.path:frontend/public/upload/}")
    private String uploadPath;

    private static final SimpleDateFormat SDF = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    @PostMapping
    public RESP apply(HttpSession session,
                      @RequestParam("start_date") String start_date,
                      @RequestParam("end_date") String end_date,
                      @RequestParam("reason") String reason,
                      @RequestParam(value = "attachment", required = false) MultipartFile file) {
        Emp emp = (Emp) session.getAttribute("emp");
        if (emp == null) {
            return RESP.error(401, "未登录");
        }
        if (start_date == null || start_date.trim().isEmpty() || end_date == null || end_date.trim().isEmpty()) {
            return RESP.error("请假开始/结束时间不能为空");
        }
        if (reason == null || reason.trim().isEmpty()) {
            return RESP.error("请假原因不能为空");
        }

        Date startDate;
        Date endDate;
        try {
            startDate = SDF.parse(start_date);
            endDate = SDF.parse(end_date);
        } catch (ParseException e) {
            return RESP.error("时间格式不正确");
        }
        if (endDate.before(startDate)) {
            return RESP.error("结束时间不能早于开始时间");
        }

        // 附件为可选项，员工可上传病假条等证明材料
        String attachmentUrl = null;
        if (file != null && !file.isEmpty()) {
            attachmentUrl = saveFile(file);
            if (attachmentUrl == null) {
                return RESP.error("附件上传失败");
            }
        }

        Leave leave = new Leave();
        leave.setId(UUID.randomUUID().toString());
        leave.setNumber(emp.getNumber());
        leave.setName(emp.getName());
        leave.setDept_name(emp.getDept_name());
        leave.setStart_date(startDate);
        leave.setEnd_date(endDate);
        leave.setReason(reason);
        leave.setAttachment(attachmentUrl);
        leave.setStatus("待审批");
        leaveDao.insert(leave);
        return RESP.ok("提交成功");
    }

    @GetMapping
    public RESP list(HttpSession session) {
        Emp emp = (Emp) session.getAttribute("emp");
        if (emp == null) {
            return RESP.error(401, "未登录");
        }
        return RESP.ok(leaveDao.selectByNumber(emp.getNumber()));
    }

    private String saveFile(MultipartFile file) {
        try {
            String original = file.getOriginalFilename();
            String ext = "";
            if (original != null && original.contains(".")) {
                ext = original.substring(original.lastIndexOf("."));
            }
            String filename = UUID.randomUUID().toString().replace("-", "") + ext;
            File dir = new File(uploadPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File dest = new File(dir, filename);
            Files.copy(file.getInputStream(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return "/upload/" + filename;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
}
