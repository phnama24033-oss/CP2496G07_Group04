//--------------------------- MAIN ---------------------------//
//  Filename	:	AiSuggestion.java
//  Purpose		:	Entity anh xa bang AiSuggestion
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Entity bang AiSuggestion. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "AiSuggestion")
public class AiSuggestion implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "suggestionId")
	private Integer suggestionId;

	@Column(name = "userId")
	private Integer userId;

	@Column(name = "eventId")
	private Integer eventId;

	@Column(name = "taskType")
	private String taskType;

	@Column(name = "modelName")
	private String modelName;

	@Column(name = "prompt")
	private String prompt;

	@Column(name = "response")
	private String response;

	@Column(name = "status")
	private String status = "DRAFT";

	@Column(name = "createdAt")
	private LocalDateTime createdAt = LocalDateTime.now();


	// Constructors -------------------------------------------------

	public AiSuggestion() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getSuggestionId() {
		return suggestionId;
	}

	public void setSuggestionId(Integer suggestionId) {
		this.suggestionId = suggestionId;
	}

	public Integer getUserId() {
		return userId;
	}

	public void setUserId(Integer userId) {
		this.userId = userId;
	}

	public Integer getEventId() {
		return eventId;
	}

	public void setEventId(Integer eventId) {
		this.eventId = eventId;
	}

	public String getTaskType() {
		return taskType;
	}

	public void setTaskType(String taskType) {
		this.taskType = taskType;
	}

	public String getModelName() {
		return modelName;
	}

	public void setModelName(String modelName) {
		this.modelName = modelName;
	}

	public String getPrompt() {
		return prompt;
	}

	public void setPrompt(String prompt) {
		this.prompt = prompt;
	}

	public String getResponse() {
		return response;
	}

	public void setResponse(String response) {
		this.response = response;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
