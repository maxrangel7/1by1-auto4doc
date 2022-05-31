package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.repository.NotaFiscalFilter;
import br.com.onebyone.auto4doc.db.repository.NotasRepository;

import br.com.onebyone.auto4doc.util.CriaExcel;
import com.amazonaws.services.s3.AmazonS3;

import com.amazonaws.services.s3.model.AmazonS3Exception;
import com.amazonaws.services.s3.model.S3Object;
import com.amazonaws.services.s3.model.S3ObjectInputStream;
import com.amazonaws.util.IOUtils;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import javax.persistence.criteria.*;

import java.io.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity_.*;

import static org.springframework.data.jpa.repository.query.QueryUtils.toOrders;

@Slf4j
@Service
public class NotaService {

    @Autowired
    private NotasRepository notasRepository;

    @PersistenceContext
    private EntityManager manager;

    private final AmazonS3 amazonS3;

    @Value("${cloud.aws.s3.files-bucketname}")
    private String bucketname;

    static final int TAMANHO_BUFFER = 4096; // 4kb

    public NotaService(AmazonS3 amazonS3) {
        this.amazonS3 = amazonS3;
    }

    public boolean salvaPdfnoS3(MultipartFile[] pdfNota){

        Arrays.stream(pdfNota).forEach(e -> {
            try{
                byte[] pdfByte = e.getBytes();
                File file = new File(e.getOriginalFilename());
                OutputStream out = new FileOutputStream(file);
                out.write(pdfByte);
                out.close();
                amazonS3.putObject(bucketname, e.getOriginalFilename(), file);
                file.delete();
            } catch (NullPointerException | IOException ex){
                log.info(ex.getMessage());
            }
        });
        return true;
    }

    public Page<NotaFiscalEntity> findAll(NotaFiscalFilter notaFiscalFilter, Pageable page) {

        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NotaFiscalEntity> criteria = builder.createQuery(NotaFiscalEntity.class);
        Root<NotaFiscalEntity> root = criteria.from(NotaFiscalEntity.class);
        //Join<NotaFiscalEntity, EstabelecimentoEntity> notaEstabelecimento = root.join(cnpjCpfEst);
        //root.fetch(estabelecimento, JoinType.LEFT);

        Predicate[] predicates = createConstraints(notaFiscalFilter, builder, root);

        Sort sort = page.isPaged() ? page.getSort() : Sort.unsorted();

        if (sort.isSorted())
            criteria.orderBy(toOrders(sort, root, builder));

        criteria.distinct(true);

        //criteria.select(root);

        criteria.where(predicates);

        TypedQuery<NotaFiscalEntity> query = manager.createQuery(criteria);

        if(page == null)
            return new PageImpl<>(query.getResultList());
        else {
            int total = query.getResultList().size();

            // Sets the offset position in the result set to start pagination
            query.setFirstResult((int) page.getOffset());

            // Sets the maximum number of entities that should be included in the page
            query.setMaxResults(page.getPageSize());

            List<NotaFiscalEntity> content = total > page.getOffset() ? query.getResultList() : Collections.emptyList();

            return new PageImpl<>(content, page, total);
        }

    }

    private Predicate[] createConstraints(NotaFiscalFilter notaFiscalFilter, CriteriaBuilder builder,  Root root ) {
        List<Predicate> predicates = new ArrayList<>();

        if (notaFiscalFilter.getEmpresa() != null) {
            predicates.add(builder.equal(root.get(empresa).get(EmpresaEntity_.cnpjCpfEmp), notaFiscalFilter.getEmpresa()));
        }
        if (notaFiscalFilter.getTomador() != null) {
            predicates.add(builder.equal(root.get(estabelecimento).get(EstabelecimentoEntity_.cnpjCpfEst), notaFiscalFilter.getTomador()));
        }
        if (notaFiscalFilter.getPrestador() != null) {
            predicates.add(builder.equal(root.get(prestador).get(PrestadorEntity_.cnpjCpfPrest), notaFiscalFilter.getPrestador()));
        }
        if (notaFiscalFilter.getNumeroNotaInicio() != null) {
            predicates.add(builder.greaterThanOrEqualTo(root.get(numeroNota.getName()), notaFiscalFilter.getNumeroNotaInicio()));
        }
        if (notaFiscalFilter.getNumeroNotaFim() != null) {
            predicates.add(builder.lessThanOrEqualTo(root.get(numeroNota.getName()), notaFiscalFilter.getNumeroNotaFim()));
        }
        if (notaFiscalFilter.getDataInicio() != null) {
            predicates.add(builder.greaterThanOrEqualTo(root.get(dhEmissao.getName()).as(LocalDate.class), notaFiscalFilter.getDataInicio()));
        }
        if (notaFiscalFilter.getDataFim() != null) {
            predicates.add(builder.lessThanOrEqualTo(root.get(dhEmissao.getName()).as(LocalDate.class), notaFiscalFilter.getDataFim()));
        }

        return predicates.toArray(new Predicate[predicates.size()]);
    }

    public File exportarAll(NotaFiscalFilter notaFiscalFilter){
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NotaFiscalEntity> criteria = builder.createQuery(NotaFiscalEntity.class);
        Root<NotaFiscalEntity> root = criteria.from(NotaFiscalEntity.class);
        //Join<NotaFiscalEntity, EstabelecimentoEntity> notaEstabelecimento = root.join(cnpjCpfEst);

        Predicate[] predicates = createConstraints(notaFiscalFilter, builder, root);

        criteria.distinct(true);
        criteria.where(predicates);

        TypedQuery<NotaFiscalEntity> query = manager.createQuery(criteria);

        List<NotaFiscalEntity> notas = query.getResultList();

        return new CriaExcel().criaFile(notas);

    }

    public String salvarNota(NotaFiscalEntity notaFiscalEntity){
        String response;
        try{
            notasRepository.save(notaFiscalEntity);
            response = "Nota salva com sucesso!";
        }catch (Exception ex){
            log.error(ex.getMessage());
            return ex.getMessage();
        }
        return response;
    }

    public File downloads(List<String> notaFiscal){
        if(notaFiscal.size() == 1) {
            String filename = notaFiscal.get(0);
            File file = new File(filename);
            try {
                S3Object s3Object = amazonS3.getObject(bucketname, filename);
                S3ObjectInputStream inputStream = s3Object.getObjectContent();
                byte[] content = IOUtils.toByteArray(inputStream);
                FileOutputStream fout = new FileOutputStream(file);
                fout.write(content);
                fout.close();
                return file;
            } catch (AmazonS3Exception | IOException e) {
                log.error(e.getMessage());
            }
        }else {

            FileOutputStream destino;
            ZipOutputStream saida;
            File file = new File("PDFs.zip");
            try {
                destino = new FileOutputStream(file);
                saida = new ZipOutputStream(new BufferedOutputStream(destino));

                for(String arq : notaFiscal){
                    add(arq, saida);
                }

                saida.close();
                return file;

            } catch (AmazonS3Exception | IOException e) {
                log.error(e.getMessage());
            }

        }
        return null;
    }

    public void add(String arquivo, ZipOutputStream saida) throws IOException {
        int cont;
        byte[] dados = new byte[TAMANHO_BUFFER];

        File file = new File(arquivo);
        S3Object s3Object = amazonS3.getObject(bucketname, arquivo);
        S3ObjectInputStream inputStream = s3Object.getObjectContent();
        byte[] content = IOUtils.toByteArray(inputStream);
        FileOutputStream fout = new FileOutputStream(file);
        fout.write(content);
        fout.close();

        BufferedInputStream origem = new BufferedInputStream(new FileInputStream(file), TAMANHO_BUFFER);
        ZipEntry entry = new ZipEntry(file.getName());
        saida.putNextEntry(entry);

        while ((cont = origem.read(dados, 0, TAMANHO_BUFFER)) != -1) {
            saida.write(dados, 0, cont);
        }

        origem.close();
    }
}
