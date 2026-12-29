//--------------------------- MAIN ---------------------------//
//  Filename	:	BannedWord.java
//  Purpose		:	Entity anh xa bang BannedWord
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
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;

/**
 * Entity bang BannedWord. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "BannedWord")
public class BannedWord implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@Column(name = "word")
	private String word;


	// Constructors -------------------------------------------------

	public BannedWord() {
	}


	// Getters and Setters ----------------------------------------

	public String getWord() {
		return word;
	}

	public void setWord(String word) {
		this.word = word;
	}
}
