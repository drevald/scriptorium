package org.helico.scriptorium.dao;

import org.helico.scriptorium.domain.AudioFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AudioFileDao extends JpaRepository<AudioFile, Long> {

    List<AudioFile> findByEntryId(Long entryId);

    Optional<AudioFile> findFirstByFilename(String filename);

    @Modifying
    @Query("UPDATE AudioFile a SET a.data = :data, a.commonsUrl = :commonsUrl WHERE a.id = :id")
    void updateData(@Param("id") Long id, @Param("commonsUrl") String commonsUrl, @Param("data") byte[] data);
}
