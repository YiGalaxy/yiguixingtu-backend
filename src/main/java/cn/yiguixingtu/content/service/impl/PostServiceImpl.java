package cn.yiguixingtu.content.service.impl;

import cn.yiguixingtu.common.web.ApiException;
import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.content.dto.AdminPostDto;
import cn.yiguixingtu.content.dto.AdminPostSummaryDto;
import cn.yiguixingtu.content.dto.PostDetailDto;
import cn.yiguixingtu.content.dto.PostStatusWrite;
import cn.yiguixingtu.content.dto.PostWrite;
import cn.yiguixingtu.content.dto.PublicPostDto;
import cn.yiguixingtu.content.entity.Category;
import cn.yiguixingtu.content.entity.Post;
import cn.yiguixingtu.content.entity.PostTag;
import cn.yiguixingtu.content.entity.Tag;
import cn.yiguixingtu.content.mapper.CategoryMapper;
import cn.yiguixingtu.content.mapper.PostMapper;
import cn.yiguixingtu.content.mapper.PostTagMapper;
import cn.yiguixingtu.content.mapper.TagMapper;
import cn.yiguixingtu.content.service.PostService;
import cn.yiguixingtu.media.entity.MediaAsset;
import cn.yiguixingtu.media.mapper.MediaAssetMapper;
import cn.yiguixingtu.site.entity.SiteSettings;
import cn.yiguixingtu.site.mapper.SiteSettingsMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class PostServiceImpl implements PostService {

    private final PostMapper postMapper;
    private final PostTagMapper postTagMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final MediaAssetMapper mediaAssetMapper;
    private final SiteSettingsMapper siteSettingsMapper;
    private final ObjectMapper objectMapper;

    public PostServiceImpl(PostMapper postMapper, PostTagMapper postTagMapper,
                           CategoryMapper categoryMapper, TagMapper tagMapper,
                           MediaAssetMapper mediaAssetMapper, SiteSettingsMapper siteSettingsMapper,
                           ObjectMapper objectMapper) {
        this.postMapper = postMapper;
        this.postTagMapper = postTagMapper;
        this.categoryMapper = categoryMapper;
        this.tagMapper = tagMapper;
        this.mediaAssetMapper = mediaAssetMapper;
        this.siteSettingsMapper = siteSettingsMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public PageData<PublicPostDto> listPublic(int page, int size, String categorySlug, String query,
                                              String sort, Boolean featured) {
        validatePage(page, size);
        validateEnum(sort, Set.of("newest", "oldest", "title"), "sort");
        Long categoryId = findEnabledCategoryId(categorySlug);
        if (StringUtils.hasText(categorySlug) && categoryId == null) {
            return new PageData<>(List.of(), page, size, 0);
        }

        Instant now = Instant.now();
        List<Post> posts = postMapper.selectList(Wrappers.<Post>lambdaQuery()
                .eq(Post::getStatus, "published")
                .eq(Post::getVisibility, "public")
                .le(Post::getPublishedAt, now)
                .eq(categoryId != null, Post::getCategoryId, categoryId)
                .and(StringUtils.hasText(query), wrapper -> wrapper
                        .like(Post::getTitle, query.trim())
                        .or().like(Post::getExcerpt, query.trim()))
                .isNotNull(Boolean.TRUE.equals(featured), Post::getFeaturedOrder)
                .isNull(Boolean.FALSE.equals(featured), Post::getFeaturedOrder));

        List<Post> filtered = posts.stream()
                .sorted(publicComparator(sort, Boolean.TRUE.equals(featured)))
                .toList();
        int from = Math.min((page - 1) * size, filtered.size());
        int to = Math.min(from + size, filtered.size());
        List<Post> slice = filtered.subList(from, to);
        Map<Long, PostRelations> relations = loadRelations(slice);
        List<PublicPostDto> items = slice.stream()
                .map(post -> publicDto(post, relations.get(post.getId())))
                .toList();
        return new PageData<>(items, page, size, filtered.size());
    }

    @Override
    public PostDetailDto getPublic(String slug) {
        Post post = postMapper.selectOne(Wrappers.<Post>lambdaQuery()
                .eq(Post::getSlug, slug)
                .eq(Post::getStatus, "published")
                .eq(Post::getVisibility, "public")
                .le(Post::getPublishedAt, Instant.now()));
        if (post == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "POST_NOT_FOUND", "文章不存在");
        }
        PostRelations relations = loadRelations(List.of(post)).get(post.getId());
        return PostDetailDto.from(post, relations.categoryName(), relations.categorySlug(), relations.publicTagNames(),
                relations.coverUrl());
    }

    @Override
    public PageData<AdminPostSummaryDto> listAdmin(int page, int size, String status, String query, Long categoryId) {
        validatePage(page, size);
        validateEnum(status, Set.of("draft", "published", "archived"), "status");
        List<Post> filtered = postMapper.selectList(Wrappers.<Post>lambdaQuery()
                        .eq(StringUtils.hasText(status), Post::getStatus, status)
                        .eq(categoryId != null, Post::getCategoryId, categoryId)
                        .and(StringUtils.hasText(query), wrapper -> wrapper
                                .like(Post::getTitle, query.trim())
                                .or().like(Post::getExcerpt, query.trim()))
                        .orderByDesc(Post::getUpdatedAt)
                        .orderByDesc(Post::getId));
        int from = Math.min((page - 1) * size, filtered.size());
        int to = Math.min(from + size, filtered.size());
        List<Post> slice = filtered.subList(from, to);
        Map<Long, PostRelations> relations = loadRelations(slice);
        List<AdminPostSummaryDto> items = slice.stream()
                .map(post -> AdminPostSummaryDto.from(post, relations.get(post.getId()).categoryName(),
                        relations.get(post.getId()).coverUrl()))
                .toList();
        return new PageData<>(items, page, size, filtered.size());
    }

    @Override
    @Transactional
    public AdminPostDto create(PostWrite request) {
        Instant now = Instant.now();
        Post post = new Post();
        post.setCreatedAt(now);
        applyWrite(post, request, true);
        postMapper.insert(post);
        replaceTags(post.getId(), request.tagIds());
        return getAdmin(post.getId());
    }

    @Override
    public AdminPostDto getAdmin(long postId) {
        Post post = requirePost(postId);
        PostRelations relations = loadRelations(List.of(post)).get(postId);
        return AdminPostDto.from(post, relations.categoryName(), relations.categorySlug(), relations.tagNames(),
                relations.tagIds(), relations.coverUrl());
    }

    @Override
    @Transactional
    public AdminPostDto update(long postId, PostWrite request) {
        Post post = requirePost(postId);
        String oldSlug = post.getSlug();
        applyWrite(post, request, false);
        postMapper.updateById(post);
        replaceTags(postId, request.tagIds());
        return getAdmin(postId);
    }

    @Override
    @Transactional
    public void delete(long postId) {
        Post post = requirePost(postId);
        removeFeaturedPostSlug(post.getSlug());
        postMapper.deleteById(postId);
    }

    private void removeFeaturedPostSlug(String slug) {
        SiteSettings settings = siteSettingsMapper.selectById(1);
        if (settings == null || !StringUtils.hasText(settings.getPayload())) return;
        try {
            Map<String, Object> config = objectMapper.readValue(settings.getPayload(), new TypeReference<>() { });
            Object value = config.get("featuredPostSlugs");
            if (!(value instanceof List<?> slugs) || !slugs.contains(slug)) return;
            config.put("featuredPostSlugs", slugs.stream().filter(String.class::isInstance)
                    .map(String.class::cast).filter(item -> !item.equals(slug)).toList());
            settings.setPayload(objectMapper.writeValueAsString(config));
            settings.setUpdatedAt(Instant.now());
            siteSettingsMapper.updateById(settings);
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "SITE_SETTINGS_SAVE_FAILED", "清理已删除文章的首页精选记录失败");
        }
    }

    @Override
    @Transactional
    public AdminPostDto updateStatus(long postId, PostStatusWrite request) {
        Post post = requirePost(postId);
        validateEnum(request.status(), Set.of("draft", "published", "archived"), "status");
        if ("published".equals(request.status())) {
            if (!StringUtils.hasText(post.getBodyMarkdown())) {
                throw new ApiException(HttpStatus.CONFLICT, "POST_BODY_REQUIRED", "文章正文不能为空");
            }
            post.setPublishedAt(request.publishedAt() == null ? Instant.now() : request.publishedAt());
        } else if (request.publishedAt() != null) {
            post.setPublishedAt(request.publishedAt());
        }
        post.setStatus(request.status());
        post.setUpdatedAt(Instant.now());
        postMapper.updateById(post);
        return getAdmin(postId);
    }

    private void applyWrite(Post post, PostWrite request, boolean creating) {
        validateEnum(request.status(), Set.of("draft", "published", "archived"), "status");
        validateEnum(request.visibility(), Set.of("public", "private"), "visibility");
        String requestedSlug = StringUtils.hasText(request.slug())
                ? normalizeSlug(request.slug())
                : (creating ? slugFromTitle(request.title()) : post.getSlug());
        ensureSlugAvailable(requestedSlug, post.getId());
        validateRelations(request.categoryId(), request.coverMediaId(), request.tagIds());

        post.setTitle(request.title().trim());
        post.setSlug(requestedSlug);
        post.setExcerpt(trimOrEmpty(request.excerpt()));
        post.setBodyMarkdown(request.bodyMarkdown());
        post.setQuote(trimToNull(request.quote()));
        post.setCoverMediaId(request.coverMediaId());
        post.setCategoryId(request.categoryId());
        post.setAuthorName("林屿");
        post.setStatus(request.status());
        post.setVisibility(request.visibility());
        if ("published".equals(request.status())) {
            post.setPublishedAt(request.publishedAt() == null ?
                    (post.getPublishedAt() == null ? Instant.now() : post.getPublishedAt()) : request.publishedAt());
        } else {
            post.setPublishedAt(request.publishedAt());
        }
        post.setFeaturedOrder(request.featuredOrder());
        post.setSeoTitle(trimToNull(request.seoTitle()));
        post.setSeoDescription(trimToNull(request.seoDescription()));
        post.setUpdatedAt(Instant.now());
    }

    private void validateRelations(Long categoryId, Long coverMediaId, List<Long> tagIds) {
        if (categoryId != null && categoryMapper.selectById(categoryId) == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CATEGORY_NOT_FOUND", "所选分类不存在");
        }
        if (coverMediaId != null && mediaAssetMapper.selectById(coverMediaId) == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MEDIA_NOT_FOUND", "所选封面媒体不存在");
        }
        if (tagIds == null || tagIds.isEmpty()) return;
        Set<Long> uniqueIds = new HashSet<>(tagIds);
        if (uniqueIds.size() != tagIds.size() || uniqueIds.contains(null)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TAG_IDS", "标签列表不能包含重复或空 ID");
        }
        if (tagMapper.selectBatchIds(uniqueIds).size() != uniqueIds.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "TAG_NOT_FOUND", "所选标签不存在");
        }
    }

    private void replaceTags(long postId, List<Long> tagIds) {
        postTagMapper.deleteByPostId(postId);
        if (tagIds == null || tagIds.isEmpty()) return;
        for (Long tagId : tagIds) {
            PostTag relation = new PostTag();
            relation.setPostId(postId);
            relation.setTagId(tagId);
            postTagMapper.insertRelation(relation);
        }
    }

    private void ensureSlugAvailable(String slug, Long excludedPostId) {
        long count = postMapper.selectCount(Wrappers.<Post>lambdaQuery()
                .eq(Post::getSlug, slug)
                .ne(excludedPostId != null, Post::getId, excludedPostId));
        if (count > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "POST_SLUG_EXISTS", "文章 slug 已被使用");
        }
    }

    private Post requirePost(long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null) throw new ApiException(HttpStatus.NOT_FOUND, "POST_NOT_FOUND", "文章不存在");
        return post;
    }

    private Long findEnabledCategoryId(String slug) {
        if (!StringUtils.hasText(slug)) return null;
        Category category = categoryMapper.selectOne(Wrappers.<Category>lambdaQuery()
                .eq(Category::getSlug, slug.trim().toLowerCase(Locale.ROOT))
                .eq(Category::getEnabled, true));
        return category == null ? null : category.getId();
    }

    private Map<Long, PostRelations> loadRelations(List<Post> posts) {
        if (posts.isEmpty()) return Map.of();
        List<Long> postIds = posts.stream().map(Post::getId).toList();
        List<PostTag> postTags = postTagMapper.selectByPostIds(postIds);
        Set<Long> tagIds = postTags.stream().map(PostTag::getTagId).collect(Collectors.toSet());
        Map<Long, Tag> tagsById = tagIds.isEmpty() ? Map.of()
                : tagMapper.selectBatchIds(tagIds).stream().collect(Collectors.toMap(Tag::getId, Function.identity()));
        Map<Long, List<Long>> tagIdsByPost = postTags.stream().collect(Collectors.groupingBy(PostTag::getPostId,
                Collectors.mapping(PostTag::getTagId, Collectors.toList())));
        Set<Long> categoryIds = posts.stream().map(Post::getCategoryId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Category> categoriesById = categoryIds.isEmpty() ? Map.of()
                : categoryMapper.selectBatchIds(categoryIds).stream().collect(Collectors.toMap(Category::getId, Function.identity()));
        Set<Long> mediaIds = posts.stream().map(Post::getCoverMediaId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, MediaAsset> mediaById = mediaIds.isEmpty() ? Map.of()
                : mediaAssetMapper.selectBatchIds(mediaIds).stream().collect(Collectors.toMap(MediaAsset::getId, Function.identity()));

        Map<Long, PostRelations> result = new HashMap<>();
        for (Post post : posts) {
            Category category = post.getCategoryId() == null ? null : categoriesById.get(post.getCategoryId());
            MediaAsset media = post.getCoverMediaId() == null ? null : mediaById.get(post.getCoverMediaId());
            List<Tag> associatedTags = tagIdsByPost.getOrDefault(post.getId(), List.of()).stream()
                    .map(tagsById::get).filter(Objects::nonNull)
                    .sorted(Comparator.comparing(Tag::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(Tag::getId))
                    .toList();
            List<Long> associatedTagIds = associatedTags.stream().map(Tag::getId).toList();
            List<String> names = associatedTags.stream().map(Tag::getName).toList();
            List<String> publicNames = associatedTags.stream().filter(tag -> Boolean.TRUE.equals(tag.getEnabled()))
                    .map(Tag::getName).toList();
            result.put(post.getId(), new PostRelations(
                    category == null ? "随笔" : category.getName(),
                    category == null ? null : category.getSlug(),
                    names, publicNames, associatedTagIds,
                    media == null ? "" : "/media/" + media.getStorageKey()));
        }
        return result;
    }

    private PublicPostDto publicDto(Post post, PostRelations relations) {
        return PublicPostDto.from(post, relations.categoryName(), relations.categorySlug(), relations.publicTagNames(),
                relations.coverUrl());
    }

    private Comparator<Post> publicComparator(String sort, boolean featured) {
        Comparator<Post> comparator = switch (sort) {
            case "oldest" -> Comparator.comparing(Post::getPublishedAt, Comparator.nullsLast(Comparator.naturalOrder()));
            case "title" -> Comparator.comparing(Post::getTitle, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparing(Post::getPublishedAt,
                    Comparator.nullsLast(Comparator.reverseOrder()));
        };
        if (featured) comparator = Comparator.comparing(Post::getFeaturedOrder,
                Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(comparator);
        return comparator.thenComparing(Post::getId);
    }

    private void validatePage(int page, int size) {
        if (page < 1 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "分页参数必须满足 page ≥ 1 且 1 ≤ size ≤ 100");
        }
    }

    private void validateEnum(String value, Set<String> allowed, String field) {
        if (value != null && !value.isBlank() && !allowed.contains(value)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_" + field.toUpperCase(Locale.ROOT), "参数 " + field + " 不合法");
        }
    }

    private String normalizeSlug(String slug) {
        String normalized = slug.trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9]+(?:[-_][a-z0-9]+)*")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SLUG", "slug 只能包含小写字母、数字、短横线或下划线");
        }
        return normalized;
    }

    private String slugFromTitle(String title) {
        String ascii = Normalizer.normalize(title, Normalizer.Form.NFKD)
                .replaceAll("[^\\p{ASCII}]", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        return normalizeSlug((ascii.isBlank() ? "post" : ascii) + "-" + UUID.randomUUID().toString().substring(0, 8));
    }

    private String trimOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private record PostRelations(String categoryName, String categorySlug, List<String> tagNames,
                                 List<String> publicTagNames, List<Long> tagIds, String coverUrl) {
    }
}
