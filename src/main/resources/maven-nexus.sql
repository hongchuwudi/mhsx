create table maven_artifacts
(
    partition_key tinyint unsigned default '0' not null,
    id            bigint auto_increment,
    group_id      varchar(500)                 not null comment 'Group ID 明文',
    artifact_id   varchar(500)                 not null comment 'Artifact ID 明文',
    version       varchar(100)                 not null comment '版本号',
    sha1          binary(20)                   null comment 'SHA1 校验和',                        # nexus文件中找不到
    md5           binary(16)                   null comment 'MD5 校验和',                         # nexus文件中找不到
    full_name     varchar(1000)                not null comment '完整名称',
    group_hash    binary(16)                   not null comment 'Group ID 的哈希，用于快速查找',
    artifact_hash binary(16)                   not null comment 'Artifact ID 的哈希',
    primary key (id, partition_key),
    constraint uk_artifact_coordinate
        unique (partition_key, group_hash, artifact_hash, version)
)comment 'Maven构件存储表'
collate = utf8mb4_unicode_ci partition by key (`partition_key`) partitions 16;

create index idx_full_name on maven_artifacts (full_name(200));
create index idx_group_artifact on maven_artifacts (partition_key, group_id(100), artifact_id(100));
create index idx_md5 on maven_artifacts (md5);
create index idx_sha1 on maven_artifacts (sha1);