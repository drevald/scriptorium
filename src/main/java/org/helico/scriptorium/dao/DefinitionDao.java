package org.helico.scriptorium.dao;

import org.helico.scriptorium.domain.Definition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DefinitionDao extends JpaRepository<Definition, Long> {

    List<Definition> findByEntryIdOrderBySenseNum(Long entryId);
}
