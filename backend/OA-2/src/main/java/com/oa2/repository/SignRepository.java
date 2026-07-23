package com.oa2.repository;

import com.oa2.pojo.Sign;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SignRepository extends ElasticsearchRepository<Sign, String> {

    // 按员工编号查询签到记录，按时间倒序
    List<Sign> findByNumberOrderByTimestampDesc(int number);

    // 按员工编号 + 日期查询（用于当日重复签到校验）
    List<Sign> findByNumberAndDateOnly(int number, String dateOnly);

    // 按员工编号 + 日期 + 类型查询（用于当日同类型重复签到校验，支持上班/下班分别签到）
    List<Sign> findByNumberAndDateOnlyAndType(int number, String dateOnly, String type);
}
