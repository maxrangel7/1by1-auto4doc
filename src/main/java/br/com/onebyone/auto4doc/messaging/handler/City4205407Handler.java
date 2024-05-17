package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City4205407Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4205407Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        prestador.setNome(content.get(0));

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City4205407Dictionary.NUMERO_NOTA)) {
                String[] strings = normalizedContent.split(":");
                nfse.setNumeroNota(strings[1]);
                nfse.setCancelada("N");
                continue;
            }

            if (normalizedContent.startsWith(City4205407Dictionary.DATA_EMISSAO)) {
                try {
                    String[] strings = normalizedContent.split(":");
                    nfse.setDhEmissao(LocalDateTime.parse(strings[1], dateFormat));
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (normalizedContent.startsWith(City4205407Dictionary.CODIGO_VERIFICACAO)) {
                String[] strings = normalizedContent.split(":");
                nfse.setCodigoVerificacao(strings[1]);
                continue;
            }

            if (normalizedContent.startsWith(City4205407Dictionary.CPF_CNPJ_PRESTADOR)) {
                String[] strings = normalizedContent.split(":");
                String prestadorId = strings[1].replaceAll("[^0-9]", "");
                prestador.setId(prestadorId);
                nfse.setPrestador(prestadorId);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 19;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 2));
                        indexVisited.add(line + 2);
                    } else if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.CPF_CNPJ_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String documentValue = content.get(line + 5).replaceAll("[^0-9]", "");
                        estabelecimento.setId(documentValue);
                        nfse.setEstabelecimento(documentValue);
                        indexVisited.add(line + 5);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.CODIGO_SERVICO)) {
                nfse.setServico(content.get(i + 7));
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City4205407Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City4205407Dictionary.CALCULO_IMPOSTO))) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line));
                    discriminacao.append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                nfse.setAliqIss(convertValueToDouble(content.get(i + 9)));
                nfse.setValorNota(convertValueToDouble(content.get(i + 14)));
                indexVisited.add(i + 9);
                indexVisited.add(i + 14);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.FLORIANOPOLIS.getCityCode(),
                        AvailableCities.FLORIANOPOLIS.getName(),
                        AvailableCities.FLORIANOPOLIS.getUf(),
                        null));
    }
}

