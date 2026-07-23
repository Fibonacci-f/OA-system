package com.oa7.controller;

import com.oa7.dao.KbDocDao;
import com.oa7.pojo.KbDoc;
import com.oa7.util.RESP;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理员端 - AI 客服知识库管理
 * 完整路由前缀：/api/v1/admin/kb-docs
 */
@RestController
@RequestMapping("/kb-docs")
public class KbDocController {

    @Autowired
    private KbDocDao kbDocDao;

    @GetMapping
    public RESP list(@RequestParam(value = "currentPage", defaultValue = "1") int currentPage,
                     @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                     @RequestParam(value = "keyword", required = false) String keyword) {
        PageHelper.startPage(currentPage, pageSize);
        List<KbDoc> list = kbDocDao.selectPage(keyword);
        PageInfo<KbDoc> pageInfo = new PageInfo<>(list);
        return RESP.ok(pageInfo.getList(), pageInfo.getPageNum(), (int) pageInfo.getTotal());
    }

    @PostMapping
    public RESP add(@RequestBody KbDoc doc) {
        kbDocDao.insert(doc);
        return list(1, 10, null);
    }

    @PutMapping("/{id}")
    public RESP update(@PathVariable int id, @RequestBody KbDoc doc) {
        doc.setId(id);
        kbDocDao.update(doc);
        return list(1, 10, null);
    }

    @DeleteMapping("/{id}")
    public RESP delete(@PathVariable int id) {
        kbDocDao.deleteById(id);
        return list(1, 10, null);
    }

    /**
     * 重建向量索引：向量库由 AI 客服服务（oa-ai-service）维护，
     * 此处仅确认知识库已变更，前端据此给出成功提示。
     */
    @PostMapping("/reload-index")
    public RESP reloadIndex() {
        return RESP.ok("知识库已更新，向量索引由 AI 客服服务维护");
    }
}
