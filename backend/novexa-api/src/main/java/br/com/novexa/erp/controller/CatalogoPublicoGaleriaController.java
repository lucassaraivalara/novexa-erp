package br.com.novexa.erp.controller;

import br.com.novexa.erp.service.CatalogoPublicoGaleriaService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.UUID;

@RestController
@RequestMapping("/v1/public/lojas/{publicId}/catalogo/produtos/{productRef}/imagens")
public class CatalogoPublicoGaleriaController {
    private static final CacheControl CACHE = CacheControl.maxAge(CatalogoPublicoGaleriaService.TTL)
            .cachePublic().mustRevalidate();
    private final CatalogoPublicoGaleriaService galeria;

    public CatalogoPublicoGaleriaController(CatalogoPublicoGaleriaService galeria) {
        this.galeria = galeria;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<byte[]> consultar(@PathVariable UUID publicId, @PathVariable String productRef,
            @RequestHeader(value = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch) {
        var resultado = galeria.consultar(publicId, productRef);
        var headers = new HttpHeaders();
        headers.setETag(resultado.etag());
        headers.setCacheControl(CACHE);
        headers.setVary(Arrays.asList(HttpHeaders.ACCEPT_ENCODING, HttpHeaders.ORIGIN));
        if (corresponde(ifNoneMatch, resultado.etag())) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).headers(headers).build();
        }
        headers.setContentType(MediaType.APPLICATION_JSON);
        return ResponseEntity.ok().headers(headers).body(resultado.corpo());
    }

    private boolean corresponde(String ifNoneMatch, String etag) {
        if (ifNoneMatch == null || ifNoneMatch.isBlank()) return false;
        return Arrays.stream(ifNoneMatch.split(","))
                .map(String::trim)
                .anyMatch(candidate -> candidate.equals("*") || candidate.equals(etag)
                        || candidate.equals("W/" + etag));
    }
}
