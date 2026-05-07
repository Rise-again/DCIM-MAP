create index if not exists idx_posts_public_created_id
    on posts(created_at desc, id desc)
    where deleted_at is null and visibility = 'public';

create index if not exists idx_comments_post_created_id
    on comments(post_id, created_at asc, id asc)
    where deleted_at is null;

create index if not exists idx_likes_target
    on likes(target_type, target_id);

create index if not exists idx_content_reports_target
    on content_reports(target_type, target_id);
