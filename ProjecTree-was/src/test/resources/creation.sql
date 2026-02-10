-- [Cleanup]
TRUNCATE TABLE node, node_tree, project_node, epic_node, story_node, task_node, advance_node, self_referencing_node RESTART IDENTITY CASCADE;

CREATE OR REPLACE PROCEDURE insert_massive_comparison_data()
    LANGUAGE plpgsql
AS
$$
DECLARE
    p_id             bigint; e_id bigint; s_id bigint; t_id bigint; a_id bigint;
    sp_id            bigint; se_id bigint; ss_id bigint; st_id bigint; sa_id bigint;
    i                int; j int; k int; l int; m int;
    num_projects     int       := 500;
    branching_factor int       := 20;
    now_ts           timestamp := NOW();
BEGIN
    -- 제약조건 검사 비활성화 (속도 극대화)
    SET session_replication_role = 'replica';

    FOR i IN 1..num_projects
        LOOP
            -- Level 1: Project
            INSERT INTO node (node_type, name, created_at, updated_at)
            VALUES ('PROJECT', 'NP ' || i, now_ts, now_ts)
            RETURNING id INTO p_id;
            INSERT INTO project_node (node_id) VALUES (p_id);
            INSERT INTO node_tree (ancestor_id, descendant_id, depth) VALUES (p_id, p_id, 0);

            INSERT INTO self_referencing_node (name, parent_id, created_at, updated_at)
            VALUES ('NP ' || i, NULL, now_ts, now_ts)
            RETURNING id INTO sp_id;

            FOR j IN 1..branching_factor
                LOOP
                    -- Level 2: Epic
                    INSERT INTO node (node_type, name, created_at, updated_at)
                    VALUES ('EPIC', 'NE ' || i || '-' || j, now_ts, now_ts)
                    RETURNING id INTO e_id;
                    INSERT INTO epic_node (node_id) VALUES (e_id);
                    INSERT INTO node_tree (ancestor_id, descendant_id, depth) VALUES (e_id, e_id, 0), (p_id, e_id, 1);

                    INSERT INTO self_referencing_node (name, parent_id, created_at, updated_at)
                    VALUES ('NE ' || i || '-' || j, sp_id, now_ts, now_ts)
                    RETURNING id INTO se_id;

                    FOR k IN 1..branching_factor
                        LOOP
                            -- Level 3: Story
                            INSERT INTO node (node_type, name, created_at, updated_at)
                            VALUES ('STORY', 'NS ' || i || '-' || j || '-' || k, now_ts, now_ts)
                            RETURNING id INTO s_id;
                            INSERT INTO story_node (node_id) VALUES (s_id);
                            INSERT INTO node_tree (ancestor_id, descendant_id, depth)
                            VALUES (s_id, s_id, 0),
                                   (p_id, s_id, 2),
                                   (e_id, s_id, 1);

                            INSERT INTO self_referencing_node (name, parent_id, created_at, updated_at)
                            VALUES ('NS ' || i || '-' || j || '-' || k, se_id, now_ts, now_ts)
                            RETURNING id INTO ss_id;

                            FOR l IN 1..branching_factor
                                LOOP
                                    -- Level 4: Task
                                    INSERT INTO node (node_type, name, created_at, updated_at)
                                    VALUES ('TASK', 'NT ' || i || '-' || j || '-' || k || '-' || l, now_ts, now_ts)
                                    RETURNING id INTO t_id;
                                    INSERT INTO task_node (node_id) VALUES (t_id);
                                    INSERT INTO node_tree (ancestor_id, descendant_id, depth)
                                    VALUES (t_id, t_id, 0),
                                           (p_id, t_id, 3),
                                           (e_id, t_id, 2),
                                           (s_id, t_id, 1);

                                    INSERT INTO self_referencing_node (name, parent_id, created_at, updated_at)
                                    VALUES ('NT ' || i || '-' || j || '-' || k || '-' || l, ss_id, now_ts, now_ts)
                                    RETURNING id INTO st_id;

                                    FOR m IN 1..2
                                        LOOP
                                            -- Level 5: Advance (Leaf)
                                            INSERT INTO node (node_type, name, created_at, updated_at)
                                            VALUES ('ADVANCE',
                                                    'NA ' || i || '-' || j || '-' || k || '-' || l || '-' || m, now_ts,
                                                    now_ts)
                                            RETURNING id INTO a_id;
                                            INSERT INTO advance_node (node_id) VALUES (a_id);
                                            INSERT INTO node_tree (ancestor_id, descendant_id, depth)
                                            VALUES (a_id, a_id, 0),
                                                   (p_id, a_id, 4),
                                                   (e_id, a_id, 3),
                                                   (s_id, a_id, 2),
                                                   (t_id, a_id, 1);

                                            INSERT INTO self_referencing_node (name, parent_id, created_at, updated_at)
                                            VALUES ('NA ' || i || '-' || j || '-' || k || '-' || l || '-' || m, st_id,
                                                    now_ts, now_ts);
                                        END LOOP;
                                END LOOP;
                        END LOOP;

                END LOOP;

            -- 5개 프로젝트마다 커밋 (5단계 뎁스는 메모리 소모가 크므로 주기를 짧게 설정)
            IF i % 5 = 0 THEN
                COMMIT;
                RAISE NOTICE '진행 상황: % / 500 프로젝트 완료', i;
            END IF;
        END LOOP;
    SET session_replication_role = 'origin';
END;
$$;

CALL insert_massive_comparison_data();