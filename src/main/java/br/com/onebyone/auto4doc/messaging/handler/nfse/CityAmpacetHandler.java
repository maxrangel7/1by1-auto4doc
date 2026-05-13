package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.CityAmpacetDictionary;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class CityAmpacetHandler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateTimeFormatter =
                new DateTimeFormatterBuilder().parseCaseInsensitive()
                        .appendPattern("dd/MM/yyyy")
                        .toFormatter();

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(CityAmpacetDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.contains(CityAmpacetDictionary.NUMERO_NOTA)) {
                String[] strings = normalizedContent.split("\\.");
                nfse.setNumeroNota(strings[1].replaceAll("\\s", ""));
                nfse.setCancelada("N");
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CityAmpacetDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CityAmpacetDictionary.DATA_HORA_EMISSAO)) {
                try {
                    String dateTime = content.get(i + 1);
                    nfse.setDhEmissao(LocalDate.parse(dateTime, dateTimeFormatter).atStartOfDay());
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
            }

            if (normalizedContent.contains(CityAmpacetDictionary.CODIGO_VERIFICACAO)) {
                String[] strings = normalizedContent.split(" ");
                nfse.setCodigoVerificacao(strings[1]);
                continue;
            }


            if (normalizedContent.contains(CityAmpacetDictionary.PRESTADOR_SERVICO)) {
                prestador.setNome(content.get(i + 2));
                int numberOfLines = i + 11;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.contains(CityAmpacetDictionary.PRESTADOR_SERVICO_CUIT)) {
                        prestador.setId(content.get(line + 1));
                        nfse.setPrestador(content.get(line + 1));
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.contains(CityAmpacetDictionary.TOMADOR_SERVICO)) {
                String[] strings = content.get(i).split(":");
                estabelecimento.setNome(strings[1].replaceAll("^\\s+", ""));

                int numberOfLines = i + 14;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.contains(CityAmpacetDictionary.TOMADOR_SERVICO_CUIT)) {
                        String[] split = content.get(line).split(":");
                        String id = split[1].replaceAll("[^0-9]", "");
                        estabelecimento.setId(id);
                        nfse.setEstabelecimento(id);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CityAmpacetDictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CityAmpacetDictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CityAmpacetDictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CityAmpacetDictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }


            if (normalizedContent.contains(CityAmpacetDictionary.ISS)) {
                nfse.setAliqIss(convertValueToDouble(normalizedContent.split(" ")[1]));
                nfse.setValorIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.AMPACET.getCityCode(),
                        AvailableCities.AMPACET.getName(),
                        AvailableCities.AMPACET.getUf(),
                        null));
    }
}
