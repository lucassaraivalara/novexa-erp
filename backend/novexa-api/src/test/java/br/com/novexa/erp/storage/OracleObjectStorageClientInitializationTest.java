package br.com.novexa.erp.storage;

import com.oracle.bmc.auth.SimpleAuthenticationDetailsProvider;
import com.oracle.bmc.http.client.HttpProvider;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class OracleObjectStorageClientInitializationTest {
    @Test
    void inicializaClienteComProviderJersey3SemConsultarMetadataDeInstancia() throws GeneralSecurityException {
        var providerHttp = HttpProvider.getDefault();
        assertThat(providerHttp.getClass().getName())
                .isEqualTo("com.oracle.bmc.http.client.jersey3.Jersey3HttpProvider");

        var gerador = KeyPairGenerator.getInstance("RSA");
        gerador.initialize(2048);
        var chave = gerador.generateKeyPair().getPrivate();
        String pem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(chave.getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        var autenticacao = SimpleAuthenticationDetailsProvider.builder()
                .tenantId("ocid1.tenancy.oc1..teste")
                .userId("ocid1.user.oc1..teste")
                .fingerprint("00:00:00:00:00:00:00:00")
                .privateKeySupplier(() -> new ByteArrayInputStream(pem.getBytes(StandardCharsets.US_ASCII)))
                .build();

        try (ObjectStorageClient client = ObjectStorageClient.builder()
                .build(autenticacao)) {
            assertThat(client).isNotNull();
        }
    }
}
