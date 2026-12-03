CREATE TABLE users (
    id uuid PRIMARY KEY,
    email varchar(254) NOT NULL UNIQUE CHECK (email = lower(btrim(email)) AND length(email) >= 3),
    password_hash text NOT NULL CHECK (length(password_hash) > 0),
    name varchar(255) NOT NULL CHECK (length(btrim(name)) > 0),
    role varchar(16) NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now() CHECK (updated_at >= created_at)
);
CREATE TABLE folders (
    id uuid PRIMARY KEY,
    owner_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    parent_id uuid,
    name varchar(255) NOT NULL CHECK (length(btrim(name)) > 0 AND name NOT IN ('.','..') AND name !~ '[[:cntrl:]/\\]'),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now() CHECK (updated_at >= created_at),
    UNIQUE (id, owner_id),
    FOREIGN KEY (parent_id, owner_id) REFERENCES folders(id, owner_id) ON DELETE RESTRICT,
    CHECK (parent_id IS DISTINCT FROM id)
);
CREATE UNIQUE INDEX uq_folders_root_name ON folders(owner_id, name) WHERE parent_id IS NULL;
CREATE UNIQUE INDEX uq_folders_child_name ON folders(owner_id, parent_id, name) WHERE parent_id IS NOT NULL;
CREATE INDEX idx_folders_parent ON folders(parent_id, owner_id);
-- Lock the owner's user row before hierarchy changes, serializing moves per owner.
-- Constraint trigger rejects indirect cycles, including direct SQL modifications.
CREATE FUNCTION prevent_folder_cycle() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    PERFORM 1 FROM users WHERE id = NEW.owner_id FOR UPDATE;
    IF EXISTS (
        WITH RECURSIVE ancestors AS (
            SELECT id, parent_id FROM folders WHERE id = NEW.parent_id
            UNION
            SELECT f.id, f.parent_id FROM folders f JOIN ancestors a ON f.id = a.parent_id
        ) SELECT 1 FROM ancestors WHERE id = NEW.id
    ) THEN
        RAISE EXCEPTION 'Folder cycle is not allowed' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER folders_no_cycles BEFORE INSERT OR UPDATE OF parent_id, owner_id
    ON folders FOR EACH ROW EXECUTE FUNCTION prevent_folder_cycle();
CREATE TABLE files (
    id uuid PRIMARY KEY,
    owner_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    folder_id uuid,
    name varchar(255) NOT NULL CHECK (length(btrim(name)) > 0 AND name NOT IN ('.','..') AND name !~ '[[:cntrl:]/\\]'),
    bucket varchar(63) NOT NULL CHECK (length(bucket) > 0),
    object_key varchar(1024) NOT NULL CHECK (length(object_key) > 0),
    size_bytes bigint NOT NULL CHECK (size_bytes > 0),
    mime_type varchar(255) NOT NULL CHECK (length(mime_type) > 0),
    checksum varchar(64) NOT NULL CHECK (checksum ~ '^[0-9a-f]{64}$'),
    storage_status varchar(16) NOT NULL DEFAULT 'UPLOADING' CHECK (storage_status IN ('UPLOADING','AVAILABLE','DELETING')),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now() CHECK (updated_at >= created_at),
    UNIQUE (bucket, object_key),
    FOREIGN KEY (folder_id, owner_id) REFERENCES folders(id, owner_id) ON DELETE RESTRICT
);
CREATE INDEX idx_files_owner_available ON files(owner_id, created_at DESC, id DESC) WHERE storage_status = 'AVAILABLE';
CREATE INDEX idx_files_folder ON files(folder_id, owner_id);
CREATE INDEX idx_files_reconcile ON files(updated_at, id) WHERE storage_status <> 'AVAILABLE';
CREATE FUNCTION set_updated_at() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN NEW.updated_at = clock_timestamp(); RETURN NEW; END $$;
CREATE TRIGGER users_updated_at BEFORE UPDATE ON users FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER folders_updated_at BEFORE UPDATE ON folders FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER files_updated_at BEFORE UPDATE ON files FOR EACH ROW EXECUTE FUNCTION set_updated_at();
