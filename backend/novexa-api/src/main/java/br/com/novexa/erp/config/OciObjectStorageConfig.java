package br.com.novexa.erp.config;

import com.oracle.bmc.Region;
import com.oracle.bmc.auth.InstancePrincipalsAuthenticationDetailsProvider;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!local")
public class OciObjectStorageConfig {
    @Bean
    @Lazy
    ObjectStorageClient objectStorageClient(@Value("${oci.region}") String region) {
        var provider = InstancePrincipalsAuthenticationDetailsProvider.builder().build();
        ObjectStorageClient client = ObjectStorageClient.builder().build(provider);
        client.setRegion(Region.fromRegionId(region));
        return client;
    }
}
