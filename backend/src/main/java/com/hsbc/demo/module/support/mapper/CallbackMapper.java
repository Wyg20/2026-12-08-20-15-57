package com.hsbc.demo.module.support.mapper;

import com.hsbc.demo.module.support.entity.CallbackTicket;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/** 回拨工单数据访问。 */
@Mapper
public interface CallbackMapper {

    @Select("SELECT * FROM callback_ticket ORDER BY create_time DESC")
    List<CallbackTicket> selectAll();

    @Insert("INSERT INTO callback_ticket(phone, subject, status) VALUES(#{phone}, #{subject}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(CallbackTicket ticket);

    @Update("UPDATE callback_ticket SET status = 'PROCESSED', assignee = #{assignee} WHERE id = #{id}")
    int markProcessed(@Param("id") Long id, @Param("assignee") String assignee);
}
