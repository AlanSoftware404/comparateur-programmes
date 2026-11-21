/** Miroir du record Java fr.comparateur.candidat.Candidat */
export interface Candidat {
  id: string;
  nom: string;
  parti: string;
  programmePublie: boolean;
}

/** Miroir de PingController.PingResponse */
export interface Ping {
  message: string;
  timestamp: string;
}
