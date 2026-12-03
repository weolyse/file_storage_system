package dev.a2.file_storage_system;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.flywaydb.core.Flyway;
import dev.a2.file_storage_system.repository.UserRepository;
import dev.a2.file_storage_system.service.StatusService;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class FileStorageSystemApplicationTests {
    @Autowired Flyway flyway;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired StatusService status;

    @Test void contextLoadsAndMigrationsAreRepeatable() {
        flyway.validate();
        assertEquals(0, flyway.migrate().migrationsExecuted);
        assertEquals("UP", status.status().status());
        assertEquals(3, jdbc.queryForObject("SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_name IN ('users','folders','files')", Integer.class));
    }

    @Test @Transactional void repositoriesMapRecordsAndHierarchyRejectsInvalidRelations() {
        jdbc.update("INSERT INTO users(id,email,password_hash,name) VALUES ('00000000-0000-0000-0000-000000000001','one@example.test','test-hash','One'), ('00000000-0000-0000-0000-000000000002','two@example.test','test-hash','Two')");
        assertEquals("One", users.findById(UUID.fromString("00000000-0000-0000-0000-000000000001")).orElseThrow().getName());
        jdbc.execute("""
            DO $$ BEGIN
            INSERT INTO folders(id,owner_id,name) VALUES ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','root');
            INSERT INTO folders(id,owner_id,parent_id,name) VALUES ('10000000-0000-0000-0000-000000000002','00000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001','child');
            BEGIN
                UPDATE folders SET parent_id='10000000-0000-0000-0000-000000000002' WHERE id='10000000-0000-0000-0000-000000000001';
                RAISE EXCEPTION 'cycle accepted';
            EXCEPTION WHEN check_violation THEN NULL; END;
            BEGIN
                INSERT INTO folders(id,owner_id,parent_id,name) VALUES ('10000000-0000-0000-0000-000000000003','00000000-0000-0000-0000-000000000002','10000000-0000-0000-0000-000000000001','foreign');
                RAISE EXCEPTION 'foreign parent accepted';
            EXCEPTION WHEN foreign_key_violation THEN NULL; END;
            INSERT INTO files(id,owner_id,folder_id,name,bucket,object_key,size_bytes,mime_type,checksum)
                VALUES ('20000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001','file.txt','originals','server-key',1,'text/plain',repeat('a',64));
            BEGIN
                UPDATE files SET owner_id='00000000-0000-0000-0000-000000000002';
                RAISE EXCEPTION 'foreign folder accepted';
            EXCEPTION WHEN foreign_key_violation THEN NULL; END;
            END $$;
            """);
    }
}
