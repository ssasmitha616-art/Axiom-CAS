package com.axiom.studio.constants

data class ScientificConstant(
    val name: String,
    val symbol: String,
    val value: String,
    val valueDouble: Double,
    val unit: String,
    val category: String,
    val description: String
)

data class FormulaItem(
    val title: String,
    val formula: String,
    val category: String, // Physics, Chemistry, Mathematics
    val description: String,
    val variables: String
)

object ScientificConstantsDatabase {

    val CONSTANTS = listOf(
        // Physics Constants
        ScientificConstant("Speed of Light in Vacuum", "c", "299,792,458", 299792458.0, "m/s", "Physics", "Exact speed of electromagnetic radiation in a vacuum."),
        ScientificConstant("Planck's Constant", "h", "6.62607015 × 10⁻³⁴", 6.62607015e-34, "J·s", "Physics", "Fundamental quantum of action."),
        ScientificConstant("Reduced Planck Constant", "ℏ", "1.054571817 × 10⁻³⁴", 1.054571817e-34, "J·s", "Physics", "Dirac constant (h / 2π)."),
        ScientificConstant("Gravitational Constant", "G", "6.67430 × 10⁻¹¹", 6.67430e-11, "m³/(kg·s²)", "Physics", "Empirical physical constant in Newton's law of gravitation."),
        ScientificConstant("Boltzmann Constant", "k_B", "1.380649 × 10⁻²³", 1.380649e-23, "J/K", "Physics", "Relates thermal energy to temperature."),
        ScientificConstant("Elementary Charge", "e", "1.602176634 × 10⁻¹⁹", 1.602176634e-19, "C", "Physics", "Electric charge carried by a single proton."),
        ScientificConstant("Mass of Electron", "m_e", "9.1093837015 × 10⁻³¹", 9.1093837015e-31, "kg", "Physics", "Rest mass of an electron."),
        ScientificConstant("Mass of Proton", "m_p", "1.67262192369 × 10⁻²⁷", 1.67262192369e-27, "kg", "Physics", "Rest mass of a proton."),
        ScientificConstant("Mass of Neutron", "m_n", "1.67492749804 × 10⁻²⁷", 1.67492749804e-27, "kg", "Physics", "Rest mass of a neutron."),
        ScientificConstant("Vacuum Permittivity", "ε₀", "8.8541878128 × 10⁻¹²", 8.8541878128e-12, "F/m", "Physics", "Electric constant of vacuum."),
        ScientificConstant("Vacuum Permeability", "μ₀", "1.25663706212 × 10⁻⁶", 1.25663706212e-6, "N/A²", "Physics", "Magnetic constant of vacuum."),
        ScientificConstant("Standard Gravity", "g", "9.80665", 9.80665, "m/s²", "Physics", "Standard acceleration due to Earth's gravity."),

        // Chemistry Constants
        ScientificConstant("Avogadro's Number", "N_A", "6.02214076 × 10²³", 6.02214076e23, "mol⁻¹", "Chemistry", "Number of constituent particles per mole."),
        ScientificConstant("Universal Gas Constant", "R", "8.314462618", 8.314462618, "J/(mol·K)", "Chemistry", "Molar gas constant in ideal gas law."),
        ScientificConstant("Faraday Constant", "F", "96,485.3321", 96485.3321, "C/mol", "Chemistry", "Electric charge per mole of electrons."),
        ScientificConstant("Stefan-Boltzmann Constant", "σ", "5.670374419 × 10⁻⁸", 5.670374419e-8, "W/(m²·K⁴)", "Chemistry", "Blackbody radiation constant."),
        ScientificConstant("Rydberg Constant", "R_∞", "1.0973731568160 × 10⁷", 1.0973731568160e7, "m⁻¹", "Chemistry", "Atomic spectroscopy constant.")
    )

    val FORMULAS = listOf(
        // Physics Formulas
        FormulaItem("Kinematic Equation (Velocity)", "v = u + a * t", "Physics", "Calculates final velocity with uniform acceleration.", "v: Final velocity, u: Initial velocity, a: Acceleration, t: Time"),
        FormulaItem("Kinematic Position", "s = u*t + 0.5*a*t^2", "Physics", "Calculates displacement under constant acceleration.", "s: Displacement, u: Initial velocity, a: Acceleration, t: Time"),
        FormulaItem("Newton's Second Law", "F = m * a", "Physics", "Relates net force, mass, and acceleration.", "F: Force (N), m: Mass (kg), a: Acceleration (m/s²)"),
        FormulaItem("Kinetic Energy", "E_k = 0.5 * m * v^2", "Physics", "Energy possessed by an object due to motion.", "E_k: Joules (J), m: Mass (kg), v: Velocity (m/s)"),
        FormulaItem("Gravitational Potential Energy", "E_p = m * g * h", "Physics", "Energy stored in object due to position in gravitational field.", "m: Mass, g: Gravitational acceleration (9.81 m/s²), h: Height"),
        FormulaItem("Einstein's Mass-Energy Equivalence", "E = m * c^2", "Physics", "Relates mass and energy.", "E: Joules, m: Mass, c: Speed of light"),
        FormulaItem("Ohm's Law", "V = I * R", "Physics", "Relates voltage, current, and electrical resistance.", "V: Voltage (V), I: Current (A), R: Resistance (Ω)"),
        FormulaItem("Wave Equation", "v = f * λ", "Physics", "Relates wave speed, frequency, and wavelength.", "v: Wave speed (m/s), f: Frequency (Hz), λ: Wavelength (m)"),

        // Chemistry Formulas
        FormulaItem("Ideal Gas Law", "P * V = n * R * T", "Chemistry", "Equation of state of a hypothetical ideal gas.", "P: Pressure, V: Volume, n: Moles, R: Gas constant (8.314), T: Temp in Kelvin"),
        FormulaItem("Molar Concentration (Molarity)", "C = n / V", "Chemistry", "Amount of solute per unit volume of solution.", "C: Molarity (mol/L), n: Moles, V: Volume (L)"),
        FormulaItem("pH Formula", "pH = -log10([H+])", "Chemistry", "Measure of hydrogen ion concentration.", "[H+]: Hydrogen ion concentration in mol/L"),
        FormulaItem("Dilution Equation", "C1 * V1 = C2 * V2", "Chemistry", "Relates initial and final concentrations during dilution.", "C1, C2: Concentrations; V1, V2: Volumes"),

        // Mathematics Formulas
        FormulaItem("Quadratic Formula", "x = (-b ± sqrt(b^2 - 4*a*c)) / (2*a)", "Mathematics", "Roots of quadratic polynomial ax² + bx + c = 0.", "a, b, c: Coefficients"),
        FormulaItem("Euler's Identity", "e^(i*π) + 1 = 0", "Mathematics", "Profound identity connecting e, i, π, 1, and 0.", "i: Imaginary unit, π: Pi"),
        FormulaItem("Compound Interest Formula", "A = P * (1 + r/n)^(n*t)", "Mathematics", "Accrued amount over time with compound interest.", "A: Final amount, P: Principal, r: Rate, n: Compound frequency, t: Time")
    )
}
