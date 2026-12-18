
import { Box, Button, Checkbox, Field, IconButton, Input, InputGroup } from "@chakra-ui/react";
import { FiEye, FiEyeOff } from "react-icons/fi";
import axios from "axios";
import api from "../../../api/api";
import "../loginPage.css";
import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { toaster } from "../../../components/ui/toaster";
import { useAuth } from "../../../context/AuthContext";
import {
  expiredSessionSearch,
  homePath,
  isSessionEndReason,
  paths,
  type SessionEndReason,
  type UserRole,
} from "../../../routes/routes";

// Texto oficial do CA8 que é falha no serviço de autenticação
const LOGIN_FAILED_MESSAGE = "Não foi possível realizar o login";

const SESSION_END_TOASTS = {
  expirada: {
    title: "Sessão inválida ou expirada",
    description: "Faça login novamente.",
    type: "error",
  },
  inatividade: {
    title: "Sessão encerrada por inatividade",
    description: "Faça login novamente para continuar.",
    type: "info",
  },
  ausente: {
    title: "Por favor realize o login",
    type: "info",
  },
} satisfies Record<
  SessionEndReason,
  { title: string; description?: string; type: "error" | "info" }
>;

type LoginPageFormProps = {
  email: string;
  password: string;
};

function LoginPageForm() {
  const navigate = useNavigate();
  const { setSession } = useAuth();

  const [email, setEmail] = useState<string>("");
  const [password, setPassword] = useState<string>("");
  const [showPassword, setShowPassword] = useState<boolean>(false);
  const [isSubmitting, setIsSubmitting] = useState<boolean>(false);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    const reason = params.get(expiredSessionSearch.key);
    if (!isSessionEndReason(reason)) {
      return;
    }
    params.delete(expiredSessionSearch.key);
    const query = params.toString();
    window.history.replaceState(null, "", query ? `${paths.login}?${query}` : paths.login);
    toaster.create(SESSION_END_TOASTS[reason]);
  }, []);

  const handleSubmit = async (formData: LoginPageFormProps): Promise<void> => {
    if (isSubmitting) {
      return;
    }

    if (!formData.email.trim() || !formData.password.trim()) {
      toaster.create({
        title: "Login inválido",
        description: "Por favor, preencha todos os campos obrigatórios.",
        type: "error",
      });
      return;
    }

    setIsSubmitting(true);

    try {
      const response = await api.post<{
        role: UserRole;
        name: string;
        accessToken: string;
      }>("/login", formData);

      setSession({
        role: response.data.role,
        name: response.data.name,
        accessToken: response.data.accessToken,
      });

      navigate(homePath(response.data.role));

    } catch (error) {
      const response = axios.isAxiosError(error)
        ? error.response
        : undefined;

      const status = response?.status;
      const offline = axios.isAxiosError(error) && !response;
      const serverError = status !== undefined && status >= 500;
      const credentialsRejected = status === 400 || status === 401;

      // 400 e 401: credenciais recusadas pela API
      if (credentialsRejected) {
        toaster.create({
          title: "Login inválido",
          description: "E-mail ou senha inválidos.",
          type: "error",
        });
        return;
      }

      // Sem resposta: problema de conexão
      if (offline) {
        toaster.create({
          title: "Erro ao entrar",
          description: "Não foi possível conectar ao servidor.",
          type: "error",
        });
        return;
      }

      // 5xx: falha no servidor ou serviço de autenticação
      if (serverError) {
        toaster.create({
          title: "Erro ao entrar",
          description:
            "Não foi possível realizar o login no momento. Tente novamente ou entre em contato com o suporte se o problema persistir.",
          type: "error",
        });
        return;
      }

      // Demais erros: mensagem genérica definida pelo CA8
      toaster.create({
        title: "Erro ao entrar",
        description: LOGIN_FAILED_MESSAGE,
        type: "error",
      });

    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <Box className="login-form">
      <Box className="login-form__header">
        <p className="login-form__title">Login</p>
      </Box>

      <Box className="login-form__fields">
        <form
          className="login-form__fields"
          onSubmit={(e) => {
            e.preventDefault();
            handleSubmit({ email, password });
          }}
          id="login-form"
        >
          <Field.Root>
            <Field.Label className="login-form__label">Email</Field.Label>
            <Input
              type="email"
              placeholder="Digite seu email"
              className="login-form__input"
              onChange={(e) => setEmail(e.target.value)}
            />
          </Field.Root>

          <Field.Root>
            <Field.Label className="login-form__label">Senha</Field.Label>
            <InputGroup
              endElement={
                <IconButton
                  type="button"
                  variant="ghost"
                  size="xs"
                  me="1"
                  aria-label={showPassword ? "Ocultar senha" : "Mostrar senha"}
                  onClick={() => setShowPassword((visible) => !visible)}
                >
                  {showPassword ? <FiEyeOff /> : <FiEye />}
                </IconButton>
              }
            >
              <Input
                type={showPassword ? "text" : "password"}
                placeholder="Digite sua senha"
                className="login-form__input login-form__input--password"
                onChange={(e) => setPassword(e.target.value)}
              />
            </InputGroup>
          </Field.Root>
        </form>
      </Box>

      <Box className="login-form__options">
        <Box className="login-form__options-row">
          <Box>
            <Checkbox.Root>
              <Checkbox.HiddenInput />
              <Checkbox.Control className="login-form__checkbox">
                <Checkbox.Indicator />
              </Checkbox.Control>
              <Checkbox.Label className="login-form__checkbox-label">
                Lembrar senha
              </Checkbox.Label>
            </Checkbox.Root>
          </Box>

          <Box>
            <a className="login-form__link" href="#">
              Esqueceu sua senha?
            </a>
          </Box>
        </Box>
      </Box>

      <Box className="login-form__actions">
        <Box>
          <Button
            form="login-form"
            type="submit"
            className="login-form__submit"
            loading={isSubmitting}
            disabled={isSubmitting}
          >
            Entrar
          </Button>
        </Box>
      </Box>

      <Box className="login-form__footer">
        <Link className="login-form__link" to={paths.registration}>
          Primeiro acesso?
        </Link>
        <a className="login-form__link" href="#">
          Perguntas frequentes
        </a>
      </Box>
    </Box>
  );
}

export default LoginPageForm;
