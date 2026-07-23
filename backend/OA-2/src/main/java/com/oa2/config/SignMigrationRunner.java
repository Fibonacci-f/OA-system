package com.oa2.config;

import com.oa2.service.impl.SignMigrationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 应用启动时自动将 MySQL 中的历史签到记录迁移到 Elasticsearch，
 * 使“签到记录”模块能展示个人以前的签到数据。迁移幂等，可重复执行。
 */
@Component
public class SignMigrationRunner implements CommandLineRunner {

    @Autowired
    private SignMigrationService signMigrationService;

    @Override
    public void run(String... args) {
        try {
            int count = signMigrationService.migrateMysqlToEs();
            System.out.println("签到历史数据迁移完成，共迁移 " + count + " 条记录到 ES 索引。");
        } catch (Exception e) {
            // 迁移失败不影响新签到等核心功能，仅打印日志
            System.err.println("签到历史数据迁移失败（不影响新签到功能）：" + e.getMessage());
        }
    }
}
