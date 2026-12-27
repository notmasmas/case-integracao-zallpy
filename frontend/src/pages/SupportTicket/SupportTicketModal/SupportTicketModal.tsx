import { Box } from "@chakra-ui/react";
import axios from "axios";
import { toaster } from "../../../components/ui/toaster";
import { useState } from "react";
import "./SupportTicketModal.css";
import { MdClose } from "react-icons/md";
import { BsSendArrowUp } from "react-icons/bs";
import { useAuth } from "../../../context/AuthContext";
import { useCustomerProjects } from "../../../api/projects";
import { createTicket, type CustomerTicket } from "../../../api/tickets";

type SupportTicketModalProps = {
  isOpen: boolean;
  onClose: () => void;
  onCreated: (ticket: CustomerTicket) => void;
};

type NewTicketDialogProps = Omit<SupportTicketModalProps, "isOpen">;

function SupportTicketModal({ isOpen, onClose, onCreated }: SupportTicketModalProps) {
  if (!isOpen) {
    return null;
  }

  return <NewTicketDialog onClose={onClose} onCreated={onCreated} />;
}

function showCreateTicketError(error: unknown) {
  if (!axios.isAxiosError<{ code?: string; message?: string }>(error)) {
    toaster.create({
      title: "Não foi possível enviar o chamado",
      description: "Tente novamente.",
      type: "error",
    });
    return;
  }

  const response = error.response;
  if (!response) {
    toaster.create({
      title: "Erro ao enviar o chamado",
      description: "Não foi possível conectar ao servidor.",
      type: "error",
    });
    return;
  }

  if (response.status === 404 && response.data?.code === "PROJECT_NOT_FOUND") {
    toaster.create({
      title: "Projeto não encontrado",
      description: "Selecione outro projeto e tente novamente.",
      type: "error",
    });
    return;
  }

  if (response.status === 400) {
    toaster.create({
      title: "Não foi possível enviar o chamado",
      description: response.data?.message ?? "Verifique os campos informados.",
      type: "error",
    });
    return;
  }

  toaster.create({
    title: "Não foi possível enviar o chamado",
    description: "Tente novamente.",
    type: "error",
  });
}

function NewTicketDialog({ onClose, onCreated }: NewTicketDialogProps) {
  const { session } = useAuth();
  const { projects, error: projectsError, loading: projectsLoading } = useCustomerProjects();
  const [chosenProjectId, setChosenProjectId] = useState<string>("");
  const [subject, setSubject] = useState<string>("");
  const [body, setBody] = useState<string>("");
  const [isSubmitting, setIsSubmitting] = useState<boolean>(false);

  const projectId =
    chosenProjectId || (projects.length === 1 ? projects[0].id : "");
  const projectsUnavailable =
    projectsLoading || projectsError !== null || projects.length === 0;
  const canSubmit =
    !projectsUnavailable &&
    projectId !== "" &&
    subject.trim() !== "" &&
    body.trim() !== "" &&
    !isSubmitting;

  const submitTicket = async (): Promise<void> => {
    if (!canSubmit) {
      return;
    }

    setIsSubmitting(true);
    try {
      const ticket = await createTicket({ projectId, title: subject, description: body });
      toaster.create({
        title: "Chamado enviado",
        description: "Seu chamado foi enviado com sucesso.",
        type: "success",
      });
      onCreated(ticket);
      onClose();
    } catch (error) {
      showCreateTicketError(error);
    } finally {
      setIsSubmitting(false);
    }
  };

  const projectStatusMessage = projectsLoading
    ? "Carregando projetos..."
    : projectsError
      ? "Não foi possível carregar os projetos."
      : projects.length === 0
        ? "Nenhum projeto disponível para abrir chamado."
        : null;

  return (
    <Box
      className="support-ticket-modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby="support-ticket-modal-title"
    >
      <Box className="support-ticket-modal__header">
        <Box className="support-ticket-modal__title">
          <h3 id="support-ticket-modal-title">Novo chamado de suporte</h3>
          <button type="button" aria-label="Fechar" onClick={onClose}>
            <MdClose aria-hidden="true" />
          </button>
        </Box>
        <span className="support-ticket-modal__subtitle">
          Seu chamado será atribuído para a equipe especializada, acompanhe seu
          chamado em ver detalhes.
        </span>
      </Box>
      <Box className="support-ticket-modal__informations">
        <Box className="support-ticket-modal__informations__item1">
          <span> Cliente solicitante:</span>
          <p title={session?.name}>{session?.name}</p>
        </Box>
      </Box>
      <Box className="support-ticket-modal__form_body">
        <form
          className="support-ticket-modal__form"
          onSubmit={(event) => {
            event.preventDefault();
            void submitTicket();
          }}
        >
          <Box className="support-ticket-project">
            <label htmlFor="support-ticket-project">Projeto *</label>
            {projectStatusMessage ? (
              <p className="support-ticket-project__status" role="status">
                {projectStatusMessage}
              </p>
            ) : (
              <select
                id="support-ticket-project"
                value={projectId}
                onChange={(event) => setChosenProjectId(event.target.value)}
              >
                {projects.length > 1 && (
                  <option value="" disabled>
                    Selecione o projeto
                  </option>
                )}
                {projects.map((project) => (
                  <option key={project.id} value={project.id}>
                    {project.name}
                  </option>
                ))}
              </select>
            )}
          </Box>
          <Box className="support-ticket-title">
            <label htmlFor="support-ticket-subject">Título *</label>
            <input
              id="support-ticket-subject"
              type="text"
              maxLength={20}
              value={subject}
              onChange={(event) => setSubject(event.target.value)}
            />
            <span className="support-ticket-character-count">
              {subject.length}/20
            </span>
          </Box>
          <Box className="support-ticket-description">
            <label htmlFor="support-ticket-body">Descrição *</label>
            <textarea
              id="support-ticket-body"
              maxLength={150}
              value={body}
              onChange={(event) => setBody(event.target.value)}
            />
            <span className="support-ticket-character-count">
              {body.length}/150
            </span>
          </Box>
          <Box className="support-ticket-modal__form__button">
            <button type="submit" disabled={!canSubmit}>
              <BsSendArrowUp aria-hidden="true" />
              {isSubmitting ? "Enviando..." : "Registrar chamado"}
            </button>
          </Box>
        </form>
      </Box>
    </Box>
  );
}

export default SupportTicketModal;
