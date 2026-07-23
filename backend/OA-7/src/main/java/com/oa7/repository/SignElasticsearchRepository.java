package com.oa7.repository;

import com.oa7.pojo.Sign;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SignElasticsearchRepository extends ElasticsearchRepository<Sign, String> {

    // 按签到状态查询（已签到 / 未签到）
    List<Sign> findByState(String state);

    // 按状态 + 日期查询（dateOnly 为 yyyy-MM-dd）
    List<Sign> findByStateAndDateOnly(String state, String dateOnly);

    // 按状态 + 日期 + 类型（a=上班 / p=下班）查询
    List<Sign> findByStateAndDateOnlyAndType(String state, String dateOnly, String type);

    // 统计某日某状态记录数
    long countByStateAndDateOnly(String state, String dateOnly);

    // 统计某日某状态某类型的记录数
    long countByStateAndDateOnlyAndType(String state, String dateOnly, String type);
}
