package com.agentControl.controlAgent.repositories;


import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import com.agentControl.controlAgent.DTOs.request.ProjectDtoRequest;
import com.agentControl.controlAgent.models.Projects;

public interface ProjectsRepository extends JpaRepository<Projects, String> {

	
	@Query(value = "SELECT name FROM tab_project where name = :name", nativeQuery = true)
	ProjectDtoRequest findProjecByName(@Param("name") String name);
	
	Optional<Projects> findBySlug(String slug);
}
