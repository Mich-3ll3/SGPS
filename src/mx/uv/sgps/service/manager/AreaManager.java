package mx.uv.sgps.service.manager;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.StringJoiner;

import mx.uv.sgps.model.dao.AreaDAO;
import mx.uv.sgps.model.dao.AuditLogDAO;
import mx.uv.sgps.model.dao.UserDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.AuditLog;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.validation.AreaValidation;
import mx.uv.sgps.model.validation.InputValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.IAreaDAO;
import mx.uv.sgps.service.interfaces.IAuditLogDAO;
import mx.uv.sgps.service.interfaces.IUserDAO;
import mx.uv.sgps.utils.TextNormalizer;

public class AreaManager {

    private static final int EXISTS = 1;
    private static final int SUCCESS = 1;
    private static final String DUPLICATE = "Registro duplicado, revisa la información";
    private static final String PERMISSION = "No tienes permiso para gestionar áreas.";
    private static final String DATABASE_ERROR = "Error de conexión con la base de datos";

    public int register(Area area) throws BusinessException, ServiceException {
        if (!InputValidation.isNotNull(area)) {
            throw new BusinessException("Los datos del área son obligatorios.");
        }
        normalize(area);
        validateRegistration(area);
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireOperator(transaction);
            IAreaDAO areaDAO = new AreaDAO(transaction);
            validateDuplicates(area, areaDAO);
            int id = areaDAO.create(area);
            if (!InputValidation.isPositive(id)) {
                throw new DataAccessException("No se obtuvo el identificador del área.", null);
            }
            saveAudit(transaction, actor, id);
            transaction.commit();
            return id;
        } catch (DataAccessException exception) {
            if (AreaDAO.isDuplicateKey(exception)) {
                throw new BusinessException(DUPLICATE);
            }
            throw new ServiceException(DATABASE_ERROR, exception);
        } catch (SQLException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public List<Area> search(String searchTerm) throws BusinessException, ServiceException {
        String criterion = TextNormalizer.normalize(searchTerm);
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireOperator(transaction);
            IAreaDAO areaDAO = new AreaDAO(transaction);
            List<Area> areas;
            if (criterion.isEmpty()) {
                areas = areaDAO.findAll();
            } else {
                areas = areaDAO.search(criterion);
            }
            transaction.commit();
            return areas;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    private User requireOperator(DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {
        User session = UserSessionManager.getCurrentUser();
        if (session == null || session.getRole() != UserRole.PERSONAL_ADMINISTRATIVO) {
            throw new BusinessException(PERMISSION);
        }
        IUserDAO userDAO = new UserDAO(transaction);
        Optional<User> actor = userDAO.findById(session.getId());
        if (!actor.isPresent() || !isActiveOperator(actor.get())) {
            throw new BusinessException(PERMISSION);
        }
        return actor.get();
    }

    private boolean isActiveOperator(User user) {
        return user.getRole() == UserRole.PERSONAL_ADMINISTRATIVO
                && user.getStatus() == UserStatus.ACTIVO;
    }

    private void normalize(Area area) {
        area.setCode(TextNormalizer.normalize(area.getCode()).toUpperCase(Locale.ROOT));
        area.setName(TextNormalizer.normalize(area.getName()));
        area.setDescription(TextNormalizer.normalize(area.getDescription()));
    }

    private void validateRegistration(Area area) throws BusinessException {
        StringJoiner errors = new StringJoiner("\n");
        if (!AreaValidation.isValidCode(area.getCode())) {
            errors.add("La clave debe contener de 1 a 10 letras, números, guiones o guiones bajos.");
        }
        if (!AreaValidation.isValidName(area.getName())) {
            errors.add("El nombre es obligatorio y debe tener hasta 100 caracteres.");
        }
        if (!AreaValidation.isValidDescription(area.getDescription())) {
            errors.add("La descripción es obligatoria y debe tener hasta 1000 caracteres.");
        }
        if (errors.length() > 0) {
            throw new BusinessException(errors.toString());
        }
    }

    private void validateDuplicates(Area area, IAreaDAO areaDAO)
            throws BusinessException, DataAccessException {
        if (areaDAO.existsByCode(area.getCode()) == EXISTS
                || areaDAO.existsByName(area.getName()) == EXISTS) {
            throw new BusinessException(DUPLICATE);
        }
    }

    private void saveAudit(DatabaseTransaction transaction, User actor, int areaId)
            throws DataAccessException {
        String actorName = TextNormalizer.normalize(actor.getFirstName() + " "
                + actor.getPaternalSurname() + " "
                + TextNormalizer.normalize(actor.getMaternalSurname()));
        AuditLog audit = new AuditLog(actor.getId(), actorName, actor.getRole());
        audit.setAction("REGISTRAR");
        audit.setEntity("AREA");
        audit.setRecordId(areaId);
        audit.setDetail("Registro de área.");
        IAuditLogDAO auditDAO = new AuditLogDAO(transaction);
        if (auditDAO.create(audit) != SUCCESS) {
            throw new DataAccessException("No se pudo registrar la auditoría.", null);
        }
    }
}
