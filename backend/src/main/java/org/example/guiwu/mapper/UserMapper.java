package org.example.guiwu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.guiwu.entity.User;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
