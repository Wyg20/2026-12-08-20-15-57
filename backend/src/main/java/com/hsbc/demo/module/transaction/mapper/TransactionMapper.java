package com.hsbc.demo.module.transaction.mapper;

import com.hsbc.demo.module.transaction.entity.TransactionRecord;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 交易流水数据访问；SQL 统一定义在 resources/mapper/TransactionMapper.xml。 */
@Mapper
public interface TransactionMapper {

    int insert(TransactionRecord record);

    /** 按账户、时间区间、类型动态筛选并分页。 */
    List<TransactionRecord> selectByCondition(@Param("accountId") Long accountId,
                                              @Param("startDate") LocalDateTime startDate,
                                              @Param("endDate") LocalDateTime endDate,
                                              @Param("type") String type,
                                              @Param("offset") int offset,
                                              @Param("size") int size);

    long countByCondition(@Param("accountId") Long accountId,
                          @Param("startDate") LocalDateTime startDate,
                          @Param("endDate") LocalDateTime endDate,
                          @Param("type") String type);

    /** 对账单/CSV 导出：按账户与月区间查询全部流水。 */
    List<TransactionRecord> selectByAccountAndMonth(@Param("accountId") Long accountId,
                                                    @Param("start") LocalDateTime start,
                                                    @Param("end") LocalDateTime end);
}
