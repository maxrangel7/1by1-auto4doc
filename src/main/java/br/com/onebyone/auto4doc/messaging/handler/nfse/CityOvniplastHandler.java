package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.CityOvniplastDictionary;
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
public class CityOvniplastHandler implements CityHandler{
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

            if (normalizedContent.contains(CityOvniplastDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.contains(CityOvniplastDictionary.CODIGO_VERIFICACAO)) {
                String[] strings = normalizedContent.split(" ");
                nfse.setCodigoVerificacao(strings[1].replaceAll("^\\s+", ""));
                continue;
            }


            if (normalizedContent.contains(CityOvniplastDictionary.PRESTADOR_SERVICO)) {
                prestador.setNome(content.get(i + 1));
                int numberOfLines = i + 14;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(CityOvniplastDictionary.CUIT)) {
                        String[] strings = lineContent.split(" ");
                        String cuit = strings[1].replaceAll("[^0-9]", "");
                        prestador.setId(cuit);
                        nfse.setPrestador(cuit);
                    } else if (lineContent.startsWith(CityOvniplastDictionary.NUMERO_NOTA)) {
                        String[] strings = lineContent.split(" ");
                        nfse.setNumeroNota(strings[1]);
                        nfse.setCancelada("N");
                        continue;
                    } else if (lineContent.startsWith(CityOvniplastDictionary.DATA_HORA_EMISSAO)) {
                        try {
                            String[] strings = lineContent.split(":");
                            nfse.setDhEmissao(LocalDate.parse(
                                    strings[1].replaceAll("^\\s+", ""),
                                    dateTimeFormatter).atStartOfDay()
                            );
                        } catch (Exception e) {
                            log.error(e.getMessage());
                        }
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.contains(CityOvniplastDictionary.TOMADOR_SERVICO)) {
                String[] strings = content.get(i).split(":");
                estabelecimento.setNome(strings[1].replaceAll("^\\s+", ""));

                int numberOfLines = i + 7;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.contains(CityOvniplastDictionary.CUIT)) {
                        String[] split = content.get(line).split(" ");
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

            if (TextSimilarityComparator.findSimilarity(CityOvniplastDictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CityOvniplastDictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CityOvniplastDictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CityOvniplastDictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }


            if (normalizedContent.contains(CityOvniplastDictionary.ISS)) {
                String aliq = normalizedContent.split(" ")[3];
                double d = convertValueToDouble(aliq,0);
                nfse.setAliqIss(convertValueToDouble(normalizedContent.split(" ")[3],0));
                nfse.setValorIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.OVNIPLAST.getCityCode(),
                        AvailableCities.OVNIPLAST.getName(),
                        AvailableCities.OVNIPLAST.getUf(),
                        null));
    }
}
