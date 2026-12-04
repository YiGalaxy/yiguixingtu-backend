package cn.yiguixingtu.content.mapper;

import cn.yiguixingtu.content.entity.PostTag;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PostTagMapper {

    @Delete("DELETE FROM post_tag WHERE post_id = #{postId}")
    int deleteByPostId(@Param("postId") long postId);

    @Insert("INSERT INTO post_tag (post_id, tag_id) VALUES (#{postId}, #{tagId})")
    int insertRelation(PostTag relation);

    @Select({"<script>", "SELECT post_id, tag_id FROM post_tag WHERE post_id IN",
            "<foreach collection='postIds' item='postId' open='(' separator=',' close=')'>",
            "#{postId}", "</foreach>", "</script>"})
    List<PostTag> selectByPostIds(@Param("postIds") List<Long> postIds);
}
