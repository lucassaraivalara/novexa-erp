"""Run inside a disposable OCI CLI container; touches only one fresh synthetic key."""
import base64
import hashlib
import json
import uuid
import oci
import urllib.request

region, namespace, bucket = "sa-saopaulo-1", "gr5dyfbsky1p", "novexa-produto-imagens"
key = f"empresas/{uuid.uuid4()}/produtos/{uuid.uuid4()}/{uuid.uuid4()}.webp"
data = base64.b64decode("UklGRiIAAABXRUJQVlA4IBYAAAAwAQCdASoBAAEADsD+JaQAA3AAAAAA")
signer = oci.auth.signers.InstancePrincipalsSecurityTokenSigner()
client = oci.object_storage.ObjectStorageClient({"region": region}, signer=signer, timeout=(10, 30))
request = urllib.request.Request("http://169.254.169.254/opc/v2/instance/",
                                 headers={"Authorization": "Bearer Oracle"})
with urllib.request.urlopen(request, timeout=10) as response:
    identity = json.load(response)["id"]
print(json.dumps({"identity": identity, "region": region, "namespace": namespace,
                  "bucket": bucket, "key": key}), flush=True)
created = False
operation = "PutObject"
try:
    response = client.put_object(namespace, bucket, key, data, content_type="image/webp", if_none_match="*")
    created = True
    print(f"PutObject HTTP {response.status}", flush=True)
    operation = "GetObject"
    response = client.get_object(namespace, bucket, key)
    received = response.data.content
    assert response.headers.get("content-type") == "image/webp"
    assert hashlib.sha256(data).digest() == hashlib.sha256(received).digest()
    print(f"GetObject HTTP {response.status}; SHA256={hashlib.sha256(received).hexdigest()}", flush=True)
finally:
    if created:
        response = client.delete_object(namespace, bucket, key)
        print(f"DeleteObject HTTP {response.status}", flush=True)
if created:
    try:
        client.get_object(namespace, bucket, key)
        raise AssertionError("Object still exists after delete")
    except oci.exceptions.ServiceError as error:
        if error.status != 404:
            raise
        print(f"GetObject after delete HTTP {error.status}; code={error.code}; PASS", flush=True)
