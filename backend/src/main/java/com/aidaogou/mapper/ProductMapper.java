package com.aidaogou.mapper;
import com.aidaogou.domain.Product; import java.util.List; import org.apache.ibatis.annotations.*;
@Mapper public interface ProductMapper { @Select("SELECT id,name,brand,category,price,stock,rating,specs,description FROM product WHERE deleted=0") List<Product> findAll(); @Update("UPDATE product SET stock=stock-#{quantity} WHERE id=#{id} AND stock>=#{quantity}") int deductStock(@Param("id")Long id,@Param("quantity")int quantity); }
