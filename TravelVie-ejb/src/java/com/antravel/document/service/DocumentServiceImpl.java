//--------------------------- MAIN ---------------------------//
//  Filename	:	DocumentServiceImpl.java
//  Purpose		:	Cai dat DocumentService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.document.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.BookingDocument;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt DocumentService. Người phụ trách module document viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class DocumentServiceImpl extends AbstractService
		implements DocumentService {

	// Methods ---------------------------------------------------

	@Override
	public BookingDocument createContract(Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public BookingDocument createInvoice(Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<BookingDocument> findDocuments(Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void markSigned(Integer documentId, Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void cancelDocument(Integer documentId, Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void sendMail(String templateType, Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}
}
