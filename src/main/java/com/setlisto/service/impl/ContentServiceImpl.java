package com.setlisto.service.impl;

import java.io.IOException;
//import java.nio.file.Files;
//import java.nio.file.Path;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.setlisto.model.ContentData;
import com.setlisto.model.ContentException;
import com.setlisto.model.ContentMetadata;
import com.setlisto.model.DataException;
import com.setlisto.service.ContentService;
import com.setlisto.utils.FileUtils;
	

public class ContentServiceImpl implements ContentService {
	
	private static Logger logger = LogManager.getLogger(ContentServiceImpl.class);
	
	private static final String CMS_BASE_FOLDER = System.getProperty("os.name").toLowerCase().contains("win")
	        ? "c:/t/cms"
	        : "/home/2027alan/cms";
	
	
	public ContentServiceImpl() { 
		
	}

	/**
	 * Genera la ruta del contenido en base a sus metadatos.
	 * Funciona tanto para guardar recursos unicos (Ejemplo: Imagen de usuario) 
	 * como para recursos variados (Ejemplo: fotos_recinto>foto1.jpg,foto2.jpg,foto3.jpg)
	 * @param metadata
	 * @return
	 */
	protected String getPath(ContentMetadata metadata) {
	    StringBuilder buffer = new StringBuilder();
	    buffer.append(CMS_BASE_FOLDER)
	          .append("/").append(metadata.getEntityType()) 
	          .append("/").append(metadata.getEntityId());

	    if (metadata.getResourceId() != null && !metadata.getResourceId().isBlank()) {
	        buffer.append("/").append(metadata.getResourceId()); // ej: fotos_recinto o pfp_image
	    }

	    // Si tiene resourceName, significa que está dentro de una subcarpeta (relación 1 a N)
	    if (metadata.getResourceName() != null && !metadata.getResourceName().isBlank()) {
	        buffer.append("/").append(metadata.getResourceName()); // ej: foto1
	    }

	    buffer.append(metadata.getFormat());
	    return buffer.toString();
	}
	
	@Override
	public ContentData getContent(ContentMetadata metadata) throws ContentException {
        String contentPath = getPath(metadata);

        try {
            byte[] raw = FileUtils.readFully(contentPath);

            ContentData data = new ContentData();
            data.setMetadata(metadata);
            data.setRaw(raw);

            return data;

        } catch (IOException ioe) {
			logger.error("Leyendo "+contentPath+": "+ioe.getMessage(), ioe);			
			throw new ContentException(contentPath, ioe);
        }
	}

	@Override
	public List<ContentData> getContents(String entityType, String entityId) throws ContentException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void save(ContentData data) throws ContentException {
		ContentMetadata metadata = data.getMetadata();
		// En qué fichero en disco se va a guarda data.
		// Convencion de nombrado.
		String contentPath = getPath(metadata);
		try {
			FileUtils.write(data.getRaw(), contentPath, false);
		} catch (IOException ioe) {
			logger.error("Guardando "+contentPath+": "+ioe.getMessage(), ioe);			
			throw new ContentException(contentPath, ioe);
		}
	}

	@Override
	public void remove(ContentMetadata metadata) throws DataException {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void remove(String id) throws DataException {
		// TODO Auto-generated method stub
		
	}
}
