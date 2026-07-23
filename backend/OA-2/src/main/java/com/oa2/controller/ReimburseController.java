package com.oa2.controller;

import com.oa2.pojo.Emp;
import com.oa2.pojo.Reimburse;
import com.oa2.dao.ReimburseDao;
import com.oa2.util.RESP;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpSession;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Date;
import java.util.UUID;

/**
 * 员工端 - 报销申请
 */
@RestController
@RequestMapping("/reimburse")
public class ReimburseController {

    @Autowired
    private ReimburseDao reimburseDao;

    @Value("${upload.path:frontend/public/upload/}")
    private String uploadPath;

    @PostMapping
    public RESP submit(HttpSession session,
                       @RequestParam("type") String type,
                       @RequestParam("amount") BigDecimal amount,
                       @RequestParam("reason") String reason,
                       @RequestParam(value = "invoice", required = false) MultipartFile file) {
        Emp emp = (Emp) session.getAttribute("emp");
        if (emp == null) {
            return RESP.error(401, "未登录");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return RESP.error("报销金额必须大于0");
        }
        if (reason == null || reason.trim().isEmpty()) {
            return RESP.error("报销事由不能为空");
        }

        String invoiceUrl = null;
        if (file != null && !file.isEmpty()) {
            invoiceUrl = saveFile(file);
            if (invoiceUrl == null) {
                return RESP.error("发票上传失败");
            }
        }

        Reimburse r = new Reimburse();
        r.setId(UUID.randomUUID().toString());
        r.setNumber(emp.getNumber());
        r.setName(emp.getName());
        r.setDept_name(emp.getDept_name());
        r.setType(type);
        r.setAmount(amount);
        r.setReason(reason);
        r.setInvoice(invoiceUrl);
        r.setStatus("待审批");
        r.setApply_time(new Date());

        reimburseDao.insert(r);
        return RESP.ok("提交成功");
    }

    @GetMapping
    public RESP list(HttpSession session) {
        Emp emp = (Emp) session.getAttribute("emp");
        if (emp == null) {
            return RESP.error(401, "未登录");
        }
        return RESP.ok(reimburseDao.selectByNumber(emp.getNumber()));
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
