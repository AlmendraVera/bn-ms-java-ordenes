package cl.duoc.bn.ordenes.service;

import jakarta.annotation.PreDestroy;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

@Component
@ConditionalOnProperty(name = "ordenes.sqs.url")
public class OrdenEventosSqs {

    public record OrdenCreada(Long ordenId) {
    }

    private static final Logger LOG = LoggerFactory.getLogger(OrdenEventosSqs.class);

    private final String url;
    private final SqsClient sqs;

    public OrdenEventosSqs(@Value("${ordenes.sqs.url}") String url,
            @Value("${AWS_REGION:us-east-1}") String region) {
        this.url = url;
        this.sqs = SqsClient.builder()
                .region(Region.of(region))
                .overrideConfiguration(config -> config.apiCallTimeout(Duration.ofSeconds(5)))
                .build();
    }

    @TransactionalEventListener
    public void publicar(OrdenCreada evento) {
        String contenido = "{\"evento\":\"ORDEN_CREADA\",\"ordenId\":" + evento.ordenId() + "}";
        try {
            sqs.sendMessage(request -> request.queueUrl(url).messageBody(contenido));
            LOG.info("ORDEN_CREADA publicada ordenId={}", evento.ordenId());
        } catch (SdkException e) {
            LOG.error("La orden {} se guardó pero no se pudo publicar su evento en SQS", evento.ordenId(), e);
        }
    }

    @PreDestroy
    public void cerrar() {
        sqs.close();
    }
}
