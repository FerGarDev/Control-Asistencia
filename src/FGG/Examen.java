package FGG;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Scanner;

public class Examen {

	private String database = "u_djdbc";
	private String hostname = "localhost";
	private String port = "3306";
	private String login = "root";
	private String pwd = "123";
	private String url = "jdbc:mariadb://" + hostname + ":" + port + "/" + database;
	private Connection conexion;

	public Examen() {
		try {
			Class.forName("org.mariadb.jdbc.Driver");
			conexion = DriverManager.getConnection(url, login, pwd);
			// Eligo este nivel de aislamiento como uno general para evitar el dirty read
			// asi permitiendo a nivel suficeinte que varios profes actuen a la vez
			conexion.setTransactionIsolation(conexion.TRANSACTION_READ_COMMITTED);
			System.out.println("Se conecto exitosamente");
		} catch (SQLException e) {
			System.err.println("No se pudo conectar a la base de datos");
		} catch (Exception e) {
			System.err.println("Error desconocido");
		}
	}

	public void mostrarAlumnos() {
		try (Statement stm = conexion.createStatement();
				ResultSet rst = stm.executeQuery("SELECT NOMBRE, APELLIDO, FALTAS FROM ALUMNOS")) {
			while (rst.next()) {
				System.out.println(
						rst.getString("NOMBRE") + " " + rst.getString("APELLIDO") + " Faltas: " + rst.getInt("FALTAS"));
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}

	public void mostrarAsistencia() {
		try (Statement stm = conexion.createStatement();
				ResultSet rst = stm.executeQuery("SELECT ALUMNOID, CLASEID, TIPO_ASISTENCIA FROM ASISTENCIA")) {
			while (rst.next()) {
				System.out.println("Id del alumno: " + rst.getString("ALUMNOID") + " Id de la clase: "
						+ rst.getString("CLASEID") + " Tipo de asistencia: " + rst.getInt("TIPO_ASISTENCIA"));
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}

	public void muestraModulos() throws SQLException {
		String moduloSelecionadoTexto = null;
		int contadorDiasSemana = 0;
		int idClase = 0;
		ArrayList<String> listaDiasDisponibles = new ArrayList<>();
		int tipoAsistencia = 0;
		conexion.setAutoCommit(false);
		Scanner sc = new Scanner(System.in);
		String sql = "SELECT ID, MODULO FROM CLASES";
		try (Statement stm = conexion.createStatement(); ResultSet rst = stm.executeQuery(sql)) {
			while (rst.next()) {
				System.out.println(rst.getInt("ID") + ": " + rst.getString("MODULO"));
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		System.out.println();
		System.out.println("Elija su modulo segun su numero: ");
		try {
			int moduloSeleccionadoID = sc.nextInt();
			if (moduloSeleccionadoID <= 11 && moduloSeleccionadoID >= 0) {
				try (PreparedStatement p1 = conexion.prepareStatement("SELECT MODULO, ID FROM CLASES WHERE ID = ?");) {

					p1.setInt(1, moduloSeleccionadoID);

					ResultSet rset = p1.executeQuery();
					while (rset.next()) {
						moduloSelecionadoTexto = rset.getString("MODULO");
						idClase = rset.getInt("ID");
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
				try (PreparedStatement p2 = conexion
						.prepareStatement("SELECT FECHA, DIA_SEMANA, HORA FROM CLASES WHERE MODULO = ?");) {

					p2.setString(1, moduloSelecionadoTexto);

					ResultSet rset = p2.executeQuery();
					while (rset.next()) {
						System.out.println(moduloSelecionadoTexto + " se imparte el " + rset.getString("DIA_SEMANA")
								+ " " + rset.getString("FECHA").charAt("FECHA".length() - 1)
								+ rset.getString("FECHA").charAt("FECHA".length()) + " a las " + rset.getInt("HORA"));
						contadorDiasSemana++;
						listaDiasDisponibles.add(rset.getString("DIA_SEMANA"));
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
				System.out.println();
				System.out.println(
						"Que dia de la semana quieres pasar lista, si son dos dias que se imparta la asignatura el primer dia es 1 y el segundo 2");
				int diaSeamanaPasarLista = sc.nextInt();
				String diaSeamanaTexto = null;
				for (int i = 0; i < listaDiasDisponibles.size() - 1; i++) {
					if (i + 1 == diaSeamanaPasarLista) {
						diaSeamanaTexto = listaDiasDisponibles.get(i);
					}
				}
				if (diaSeamanaPasarLista >= 1 && diaSeamanaPasarLista <= contadorDiasSemana) {
					try (Statement stm = conexion.createStatement();
							ResultSet rst = stm.executeQuery("SELECT ID, NOMBRE, APELLIDO, FALTAS FROM ALUMNOS")) {
						while (rst.next()) {
							if (rst.getString("APELLIDO") == null) {
								System.out.println(
										rst.getString("NOMBRE") + " Sin apellido Faltas: " + rst.getInt("FALTAS"));
							} else {
								System.out.println(rst.getString("NOMBRE") + " " + rst.getString("APELLIDO")
										+ " Faltas: " + rst.getInt("FALTAS"));
							}
							System.out.println("Parcialemnte(1), No asistio(2), Si asistio(3)");
							tipoAsistencia = sc.nextInt();
							if (tipoAsistencia < 1 || tipoAsistencia > 3) {
								while (tipoAsistencia < 1 || tipoAsistencia > 3) {
									System.out.println("ERROR, Introduce un numero correcto");
									tipoAsistencia = sc.nextInt();
								}
							}
							if (tipoAsistencia == 3) {
								tipoAsistencia = 0;

							}
							try (PreparedStatement p3 = conexion
									.prepareStatement("UPDATE ALUMNOS SET FALTAS = FALTAS + ? WHERE NOMBRE = ?");
									PreparedStatement p4 = conexion.prepareStatement(
											"INSERT INTO ASISTENCIA (ALUMNOID, CLASEID, TIPO_ASISTENCIA) VALUES (?, ?, ?)")) {

								p3.setInt(1, tipoAsistencia);
								p3.setString(2, rst.getString("NOMBRE"));
								p3.executeUpdate();

								p4.setInt(1, rst.getInt("ID"));
								p4.setInt(2, idClase);
								p4.setInt(3, tipoAsistencia);
								p4.executeUpdate();

								conexion.commit();

							} catch (SQLException e) {
								e.printStackTrace();
								conexion.rollback();
							}

						}
					} catch (SQLException e) {
						e.printStackTrace();
					}
				} else {
					System.out.println("Ese dia no existe");
				}
			} else {
				System.out.println("Ese modulo no existe");
			}
		} catch (InputMismatchException e) {
			System.err.println("Debes de usar un numero");
		} finally {
			try {
				conexion.setAutoCommit(true);
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	}

	public void interaccion() throws SQLException {
		Scanner sc = new Scanner(System.in);
		int seleccion = -1;
		while (seleccion != 4) {
			try {
				if (seleccion != 4) {
					System.out.println("--------------");
					System.out.println("1.Ver modulos");
					System.out.println("2.Ver alumnos con faltas");
					System.out.println("3.Ver asistencia");
					System.out.println("4.Salir");
					System.out.println("--------------");
					seleccion = sc.nextInt();
					switch (seleccion) {
					case 1:
						muestraModulos();
						break;
					case 2:
						mostrarAlumnos();
						break;
					case 3:
						mostrarAsistencia();
						break;
					case 4:
						System.out.println("Hasta la proxima");
						break;
					default:
						System.out.println("Introduce un numero correcto");
					}
				}
			} catch (InputMismatchException e) {
				System.err.println("Debes de usar un numero");
				sc.nextLine();
			}
		}
	}

	public static void main(String[] args) {
		Examen examen = new Examen();
		try {
			examen.interaccion();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}
}
