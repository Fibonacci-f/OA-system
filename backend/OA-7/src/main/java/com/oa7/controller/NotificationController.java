package com.oa7.controller;

import com.oa7.pojo.Admin;
import com.oa7.pojo.Notification;
import com.oa7.dao.NotificationDao;
import com.oa7.util.RESP;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpSession;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

/**
 * 管理员端 - 通知公告管理（发布 / 编辑 / 置顶 / 删除）
 */
@RestController
@RequestMapping("/notification")
public class NotificationController {

    @Autowired
    private NotificationDao notificationDao;

    @Value("${upload.path:frontend/public/upload/}")
    private String uploadPath;

    /** 分页列表 */
    @GetMapping
    public RESP list(@RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                     @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                     @RequestParam(value = "keyword", required = false) String keyword) {
        PageHelper.startPage(currentPage, pageSize);
        List<Notification> list = notificationDao.selectPage(keyword);
        PageInfo<Notification> pi = new PageInfo<>(list);
        return RESP.ok(pi.getList(), pi.getPageNum(), (int) pi.getTotal());
    }

    /** 发布公告（支持附件上传） */
    @PostMapping
    public RESP add(@RequestParam("title") String title,
                    @RequestParam("content") String content,
                    @RequestParam("is_top") String isTop,
                    @RequestParam("is_urgent") String isUrgent,
                    @RequestParam(value = "attachment", required = false) MultipartFile file,
                    HttpSession session) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return RESP.error(401, "未登录");
        }
        if (title == null || title.trim().isEmpty()) {
            return RESP.error("标题不能为空");
        }

        Notification n = new Notification();
        n.setId(UUID.randomUUID().toString());
        n.setTitle(title.trim());
        n.setContent(content);
        n.setPublisher(admin.getName());
        n.setIs_top(parseFlag(isTop));
        n.setIs_urgent(parseFlag(isUrgent));
        n.setAttachment(saveAttachment(file));

        notificationDao.insert(n);
        return RESP.ok("发布成功");
    }

    /** 编辑公告（支持替换附件） */
    @PutMapping("/{id}")
    public RESP update(@PathVariable String id,
                       @RequestParam("title") String title,
                       @RequestParam("content") String content,
                       @RequestParam("is_top") String isTop,
                       @RequestParam("is_urgent") String isUrgent,
                       @RequestParam(value = "attachment", required = false) MultipartFile file,
                       @RequestParam(value = "clearAttachment", defaultValue = "0") int clearAttachment) {
        if (title == null || title.trim().isEmpty()) {
            return RESP.error("标题不能为空");
        }

        Notification n = notificationDao.selectById(id);
        if (n == null) {
            return RESP.error("公告不存在");
        }

        n.setTitle(title.trim());
        n.setContent(content);
        n.setIs_top(parseFlag(isTop));
        n.setIs_urgent(parseFlag(isUrgent));
        if (file != null && !file.isEmpty()) {
            n.setAttachment(saveAttachment(file));
        } else if (clearAttachment == 1) {
            n.setAttachment(null);
        }

        notificationDao.update(n);
        return RESP.ok("更新成功");
    }

    /** 切换置顶 */
    @PutMapping("/{id}/top")
    public RESP toggleTop(@PathVariable String id, @RequestParam int is_top) {
        notificationDao.updateTop(id, is_top);
        return RESP.ok("ok");
    }

    /** 删除公告（级联清理已读记录） */
    @DeleteMapping("/{id}")
    public RESP delete(@PathVariable String id) {
        notificationDao.deleteReads(id);
        notificationDao.deleteById(id);
        return RESP.ok("删除成功");
    }

    private int parseFlag(String value) {
        try {
            return (value == null || value.isEmpty()) ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return "true".equalsIgnoreCase(value) || "1".equals(value) ? 1 : 0;
        }
    }

    private String saveAttachment(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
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
