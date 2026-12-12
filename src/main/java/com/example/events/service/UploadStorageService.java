package com.example.events.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

@Service
public class UploadStorageService {
    private final Path root;
    public UploadStorageService(@Value("${app.upload-dir:uploads}") String directory){root=Path.of(directory).toAbsolutePath().normalize();}
    public String store(MultipartFile file,String folder){
        if(file==null||file.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose an image to upload");
        String ext=switch(file.getContentType()==null?"":file.getContentType().toLowerCase()){
            case "image/jpeg"->".jpg";case "image/png"->".png";case "image/webp"->".webp";case "image/avif"->".avif";
            default->throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"Upload a JPG, PNG, WebP, or AVIF image");
        };
        if(file.getSize()>5L*1024*1024)throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,"Images must be 5 MB or smaller");
        String name=UUID.randomUUID()+ext;Path directory=root.resolve(folder).normalize();Path target=directory.resolve(name).normalize();
        if(!target.startsWith(root))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid upload path");
        try{Files.createDirectories(directory);file.transferTo(target);}catch(IOException e){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Could not store the uploaded image");}
        return "/uploads/"+folder+"/"+name;
    }
    public Path root(){return root;}
    public void delete(String publicPath){if(publicPath==null||!publicPath.startsWith("/uploads/"))return;Path target=root.resolve(publicPath.substring("/uploads/".length())).normalize();if(target.startsWith(root))try{Files.deleteIfExists(target);}catch(IOException ignored){}}
}
