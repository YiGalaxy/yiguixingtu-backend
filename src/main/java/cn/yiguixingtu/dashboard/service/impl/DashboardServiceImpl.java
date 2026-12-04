package cn.yiguixingtu.dashboard.service.impl;

import cn.yiguixingtu.content.entity.Post;
import cn.yiguixingtu.content.mapper.PostMapper;
import cn.yiguixingtu.dashboard.dto.DashboardDto;
import cn.yiguixingtu.dashboard.service.DashboardService;
import cn.yiguixingtu.interaction.entity.PostComment;
import cn.yiguixingtu.interaction.entity.VisitorMessage;
import cn.yiguixingtu.interaction.mapper.PostCommentMapper;
import cn.yiguixingtu.interaction.mapper.VisitorMessageMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;

@Service
public class DashboardServiceImpl implements DashboardService {
    private final PostMapper postMapper;
    private final PostCommentMapper commentMapper;
    private final VisitorMessageMapper messageMapper;
    public DashboardServiceImpl(PostMapper postMapper, PostCommentMapper commentMapper,
                                VisitorMessageMapper messageMapper) {
        this.postMapper = postMapper;
        this.commentMapper = commentMapper;
        this.messageMapper = messageMapper;
    }
    @Override public DashboardDto getDashboard() {
        return new DashboardDto(
                postMapper.selectCount(Wrappers.<Post>lambdaQuery().eq(Post::getStatus, "published")),
                postMapper.selectCount(Wrappers.<Post>lambdaQuery().eq(Post::getStatus, "draft")),
                commentMapper.selectCount(Wrappers.<PostComment>lambdaQuery().eq(PostComment::getStatus, "pending")),
                messageMapper.selectCount(Wrappers.<VisitorMessage>lambdaQuery().eq(VisitorMessage::getStatus, "new")));
    }
}
