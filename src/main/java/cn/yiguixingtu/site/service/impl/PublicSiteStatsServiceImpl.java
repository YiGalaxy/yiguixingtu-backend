package cn.yiguixingtu.site.service.impl;

import cn.yiguixingtu.content.entity.Category;
import cn.yiguixingtu.content.entity.Post;
import cn.yiguixingtu.content.mapper.CategoryMapper;
import cn.yiguixingtu.content.mapper.PostMapper;
import cn.yiguixingtu.site.dto.PublicSiteStatsDto;
import cn.yiguixingtu.site.mapper.SiteMetricMapper;
import cn.yiguixingtu.site.service.PublicSiteStatsService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;

@Service
public class PublicSiteStatsServiceImpl implements PublicSiteStatsService {
    private final PostMapper postMapper;
    private final CategoryMapper categoryMapper;
    private final SiteMetricMapper metricMapper;

    public PublicSiteStatsServiceImpl(PostMapper postMapper, CategoryMapper categoryMapper,
                                     SiteMetricMapper metricMapper) {
        this.postMapper = postMapper;
        this.categoryMapper = categoryMapper;
        this.metricMapper = metricMapper;
    }

    @Override
    public PublicSiteStatsDto getStats() {
        long published = postMapper.selectCount(Wrappers.<Post>lambdaQuery()
                .eq(Post::getStatus, "published").eq(Post::getVisibility, "public"));
        long categories = categoryMapper.selectCount(Wrappers.<Category>lambdaQuery()
                .eq(Category::getEnabled, true));
        Category notesCategory = categoryMapper.selectOne(Wrappers.<Category>lambdaQuery()
                .eq(Category::getEnabled, true)
                .and(query -> query.eq(Category::getSlug, "essay").or().eq(Category::getName, "随笔"))
                .last("LIMIT 1"));
        long notes = notesCategory == null ? 0 : postMapper.selectCount(Wrappers.<Post>lambdaQuery()
                .eq(Post::getStatus, "published").eq(Post::getVisibility, "public")
                .eq(Post::getCategoryId, notesCategory.getId()));
        Long views = metricMapper.selectSiteViews();
        return new PublicSiteStatsDto(published, categories, notes, views == null ? 0 : views);
    }

    @Override
    public void recordView() {
        metricMapper.incrementSiteViews();
    }
}
