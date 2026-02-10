-- Delete existing noise data to prevent duplicates
DELETE FROM node_tree WHERE descendant_id IN (SELECT id FROM node WHERE name LIKE 'Noise%');
DELETE FROM node WHERE name LIKE 'Noise%';
DELETE FROM self_referencing_node WHERE name LIKE 'Noise%';

-- 1. Self-Referencing Table Noise (20M rows)
INSERT INTO self_referencing_node (name, created_at, updated_at)
SELECT 'Noise ' || i, NOW(), NOW()
FROM generate_series(1, 20000000) AS i;

-- 2. Node Table Noise (20M rows)
-- Assuming the sequence for node table is node_id_seq or handled by IDENTITY
INSERT INTO node (node_type, name, created_at, updated_at)
SELECT 'EPIC', 'Noise ' || i, NOW(), NOW()
FROM generate_series(1, 20000000) AS i;

-- 3. NodeTree (Closure Table) Identity Paths (20M rows)
-- This represents 20 million independent nodes (roots) in the closure table
INSERT INTO node_tree (ancestor_id, descendant_id, depth)
SELECT id, id, 0 
FROM node 
WHERE name LIKE 'Noise%';
