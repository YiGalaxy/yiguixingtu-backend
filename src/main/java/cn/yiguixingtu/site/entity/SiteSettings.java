package cn.yiguixingtu.site.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.Instant;

@TableName("site_settings")
public class SiteSettings {
    @TableId private Integer id;
    private String payload;
    private Instant updatedAt;
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
