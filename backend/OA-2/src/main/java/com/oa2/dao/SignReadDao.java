package com.oa2.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Mapper
@Repository
public interface SignReadDao {

    // 读取 MySQL 中历史签到记录（day.sign 表），用于迁移到 Elasticsearch
    @Select("SELECT id, signDate, number, state, type, sign_address FROM day.sign")
    List<Map<String, Object>> selectAllSign();
}
