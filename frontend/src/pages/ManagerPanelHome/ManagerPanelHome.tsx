import { Flex, Heading } from "@chakra-ui/react";
import styles from "./ManagerPanelHome.module.css";

// Página provisória do Painel do Gerente (/gerente): fica sem conteúdo por decisão do time.
// Os chamados da equipe estão em /gerente/chamados (ManagerTickets).
function ManagerPanelHome() {
  return (
    <Flex as="section" className={styles.page}>
      <Heading as="h1" className={styles.title}>
        Esta página ainda está em construção! :)
      </Heading>
    </Flex>
  );
}

export default ManagerPanelHome;
