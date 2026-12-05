package cn.yiguixingtu.site.mapper;

import cn.yiguixingtu.site.entity.SiteMetric;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SiteMetricMapper extends BaseMapper<SiteMetric> {
    @Select("SELECT metric_value FROM site_metric WHERE metric_key = 'site_views'")
    Long selectSiteViews();

    @Update("UPDATE site_metric SET metric_value = metric_value + 1 WHERE metric_key = 'site_views'")
    int incrementSiteViews();
}
