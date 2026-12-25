package com.example.data.exam

import com.example.data.local.ExamSyllabusChapterEntity
import com.example.data.local.ExamSyllabusVersionEntity

/**
 * Versioned official syllabus catalogue maintaining SEPARATE trees for:
 * 1. JEE Main Paper 1 (B.E./B.Tech.) — 54 official units (20 Physics, 20 Chemistry, 14 Mathematics)
 *    sourced from https://jeemain.nta.nic.in/
 * 2. JEE Advanced — official unit structure sourced from https://jeeadv.ac.in/
 *
 * NOTE: Class 11 / Class 12 classification is an INTERNAL educational mapping for student convenience,
 * NOT an official NTA or IIT JEE classification.
 */
object OfficialSyllabusCatalog {
    const val JEE_MAIN_VERSION_ID = "jee_main_2027_v1"
    const val JEE_ADV_VERSION_ID = "jee_adv_2026_v1"
    const val JEE_MAIN_OFFICIAL_URL = "https://jeemain.nta.nic.in/"
    const val JEE_ADV_OFFICIAL_URL = "https://jeeadv.ac.in/"
    const val VERIFIED_DATE = "2026-12-25"

    fun buildVersions(): List<ExamSyllabusVersionEntity> = listOf(
        ExamSyllabusVersionEntity(
            id = JEE_MAIN_VERSION_ID,
            examType = "JEE_MAIN",
            versionCode = "2027.1",
            title = "JEE Main Paper 1 (B.E./B.Tech.) — 54 Official Units",
            officialSourceUrl = JEE_MAIN_OFFICIAL_URL,
            lastVerifiedDate = VERIFIED_DATE,
            notes = "Unit-level structure aligned with the latest published NTA Paper 1 syllabus (20 Physics, 20 Chemistry, 14 Mathematics). Verify subtopic updates directly on jeemain.nta.nic.in before final exam cycles. Class 11/12 tags are internal study labels only.",
            isActive = true,
        ),
        ExamSyllabusVersionEntity(
            id = JEE_ADV_VERSION_ID,
            examType = "JEE_ADVANCED",
            versionCode = "2026.1",
            title = "JEE Advanced — Physics, Chemistry & Mathematics",
            officialSourceUrl = JEE_ADV_OFFICIAL_URL,
            lastVerifiedDate = VERIFIED_DATE,
            notes = "Structured against the latest published JEE Advanced syllabus framework on jeeadv.ac.in. Supports future versioned updates when new official brochures are released. Class 11/12 tags are internal study labels only.",
            isActive = true,
        ),
    )

    private fun ch(
        versionId: String,
        examType: String,
        subject: String,
        unitNumber: Int,
        unitName: String,
        chapterName: String,
        subtopics: List<String>,
        classLevel: String,
    ): ExamSyllabusChapterEntity {
        val code = "${examType.lowercase()}_${subject.lowercase().take(3)}_u$unitNumber"
        return ExamSyllabusChapterEntity(
            id = code,
            syllabusVersionId = versionId,
            examType = examType,
            subject = subject,
            unitNumber = unitNumber,
            unitName = unitName,
            chapterName = chapterName,
            subtopicsCsv = subtopics.joinToString("|"),
            internalClassLevel = classLevel,
        )
    }

    fun buildJeeMainChapters(): List<ExamSyllabusChapterEntity> = listOf(
        // ==================== PHYSICS (20 Official Units) ====================
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 1, "Unit 1", "Physics and Measurement",
            listOf("Units of measurement", "SI units", "Fundamental & derived units", "Least count", "Significant figures", "Errors in measurements", "Dimensions & dimensional analysis"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 2, "Unit 2", "Kinematics",
            listOf("Frame of reference", "Motion in a straight line", "Position-time & velocity-time graphs", "Vectors & projectile motion", "Uniform circular motion", "Relative velocity"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 3, "Unit 3", "Laws of Motion",
            listOf("Force & inertia", "Newton's laws", "Impulse & momentum conservation", "Static & kinetic friction", "Dynamics of uniform circular motion", "Banking of roads"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 4, "Unit 4", "Work, Energy, and Power",
            listOf("Work by constant & variable force", "Kinetic & potential energy", "Work-energy theorem", "Conservative forces", "Elastic & inelastic collisions", "Power & vertical circle"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 5, "Unit 5", "Rotational Motion",
            listOf("Centre of mass", "Torque & angular momentum", "Conservation of angular momentum", "Moment of inertia", "Parallel & perpendicular axes theorems", "Rolling motion & rigid body equilibrium"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 6, "Unit 6", "Gravitation",
            listOf("Universal law of gravitation", "Variation of g", "Kepler's laws", "Gravitational potential & potential energy", "Escape velocity", "Orbital velocity & satellites"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 7, "Unit 7", "Properties of Solids and Liquids",
            listOf("Elastic behaviour & Hooke's law", "Young's, bulk & shear moduli", "Pressure & Pascal's law", "Viscosity & Stokes' law", "Bernoulli's principle", "Surface tension & capillarity", "Heat transfer & calorimetry"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 8, "Unit 8", "Thermodynamics",
            listOf("Thermal equilibrium & zeroth law", "First law of thermodynamics", "Isothermal & adiabatic processes", "Second law of thermodynamics", "Reversible & irreversible processes"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 9, "Unit 9", "Kinetic Theory of Gases",
            listOf("Equation of state of ideal gas", "Kinetic theory assumptions", "RMS speed & pressure", "Degrees of freedom", "Equipartition of energy", "Specific heat capacities", "Mean free path"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 10, "Unit 10", "Oscillations and Waves",
            listOf("Simple harmonic motion (SHM)", "Energy in SHM", "Simple pendulum", "Wave motion & superposition", "Standing waves in strings & organ pipes", "Beats & resonance"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 11, "Unit 11", "Electrostatics",
            listOf("Coulomb's law", "Electric field & dipole", "Electric flux & Gauss's law", "Electric potential & equipotential surfaces", "Conductors & dielectrics", "Capacitors & stored energy"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 12, "Unit 12", "Current Electricity",
            listOf("Electric current & drift velocity", "Ohm's law & resistivity", "Series & parallel combinations", "EMF & internal resistance", "Kirchhoff's laws", "Wheatstone & metre bridge"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 13, "Unit 13", "Magnetic Effects of Current and Magnetism",
            listOf("Biot-Savart law", "Ampere's circuital law", "Lorentz force & cyclotron motion", "Force between parallel conductors", "Moving coil galvanometer", "Bar magnet & magnetic materials"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 14, "Unit 14", "Electromagnetic Induction and Alternating Currents",
            listOf("Faraday's law & Lenz's law", "Motional EMF & eddy currents", "Self & mutual inductance", "AC peak & RMS values", "LCR series circuit & resonance", "Power factor & transformers"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 15, "Unit 15", "Electromagnetic Waves",
            listOf("Displacement current", "EM wave characteristics", "Transverse nature", "Electromagnetic spectrum & uses"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 16, "Unit 16", "Optics",
            listOf("Reflection & spherical mirrors", "Refraction & total internal reflection", "Thin lenses & prism", "Optical instruments", "Huygens' principle & Young's double slit", "Diffraction & polarization"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 17, "Unit 17", "Dual Nature of Matter and Radiation",
            listOf("Photoelectric effect", "Einstein's photoelectric equation", "Photon energy & momentum", "de Broglie wavelength & matter waves"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 18, "Unit 18", "Atoms and Nuclei",
            listOf("Rutherford & Bohr atomic models", "Hydrogen spectrum", "Composition & size of nucleus", "Mass defect & binding energy", "Nuclear fission & fusion"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 19, "Unit 19", "Electronic Devices",
            listOf("Semiconductors & doping", "p-n junction diode", "Forward/reverse bias & rectifier", "Zener diode voltage regulator", "Logic gates (AND, OR, NOT, NAND, NOR)"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "PHYSICS", 20, "Unit 20", "Experimental Skills",
            listOf("Vernier calipers & screw gauge", "Simple pendulum graph", "Metre scale & Young's modulus", "Metre bridge & Ohm's law", "Galvanometer conversion", "Focal length & prism experiments"), "CLASS_12"),

        // ==================== CHEMISTRY (20 Official Units) ====================
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 1, "Unit 1", "Some Basic Concepts in Chemistry",
            listOf("Laws of chemical combination", "Mole concept & molar mass", "Empirical & molecular formulae", "Stoichiometry & limiting reagent", "Molarity & molality"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 2, "Unit 2", "Atomic Structure",
            listOf("Bohr model & spectra", "Dual nature & Heisenberg uncertainty", "Quantum mechanical model", "Quantum numbers & orbital shapes", "Aufbau, Pauli & Hund rules"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 3, "Unit 3", "Chemical Bonding and Molecular Structure",
            listOf("Ionic & covalent bonding", "Fajans' rules & lattice enthalpy", "VSEPR theory", "Hybridization & resonance", "Molecular Orbital Theory (MOT)", "Hydrogen bonding"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 4, "Unit 4", "Chemical Thermodynamics",
            listOf("First law, enthalpy & internal energy", "Hess's law & bond enthalpies", "Entropy & spontaneity", "Gibbs energy & equilibrium constant"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 5, "Unit 5", "Solutions",
            listOf("Concentration units", "Raoult's law & ideal/non-ideal solutions", "Colligative properties", "van 't Hoff factor & abnormal molar mass"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 6, "Unit 6", "Equilibrium",
            listOf("Law of mass action", "Kp & Kc relationships", "Le Chatelier's principle", "Acids, bases, pH & buffers", "Solubility product (Ksp) & common ion effect"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 7, "Unit 7", "Redox Reactions and Electrochemistry",
            listOf("Oxidation number & balancing", "Conductance & Kohlrausch's law", "Galvanic cells & Nernst equation", "Faraday's laws of electrolysis", "Batteries & fuel cells"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 8, "Unit 8", "Chemical Kinetics",
            listOf("Rate law & order of reaction", "Zero & first order integrated equations", "Half-life", "Arrhenius equation & activation energy", "Collision theory"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 9, "Unit 9", "Classification of Elements and Periodicity in Properties",
            listOf("Modern periodic table", "s, p, d, f block classification", "Atomic & ionic radii", "Ionization enthalpy", "Electron gain enthalpy & electronegativity"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 10, "Unit 10", "p-Block Elements",
            listOf("Groups 13 to 18 electronic configuration", "General trends in physical & chemical properties", "Unique behaviour of first element in each group"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 11, "Unit 11", "d- and f-Block Elements",
            listOf("Transition metal properties & oxidation states", "Catalytic & magnetic behaviour", "K2Cr2O7 & KMnO4", "Lanthanoid contraction & actinoids"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 12, "Unit 12", "Coordination Compounds",
            listOf("Werner's theory & nomenclature", "Isomerism", "Valence Bond Theory (VBT)", "Crystal Field Theory (CFT)", "Magnetic moment & spectrochemical series"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 13, "Unit 13", "Purification and Characterisation of Organic Compounds",
            listOf("Crystallization, distillation & chromatography", "Detection of N, S, halogens", "Quantitative estimation (Dumas, Kjeldahl, Carius)"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 14, "Unit 14", "Some Basic Principles of Organic Chemistry",
            listOf("IUPAC nomenclature", "Electronic displacements (inductive, resonance, hyperconjugation)", "Carbocations, carbanions & free radicals", "Isomerism & stereochemistry basics"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 15, "Unit 15", "Hydrocarbons",
            listOf("Alkanes & conformations", "Alkenes & Markovnikov/anti-Markovnikov addition", "Alkynes & acidity", "Benzene aromaticity & electrophilic substitution"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 16, "Unit 16", "Organic Compounds Containing Halogens",
            listOf("C-X bond nature", "SN1 & SN2 mechanisms", "Elimination reactions (E1/E2)", "Aryl halides & polyhalogen compounds"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 17, "Unit 17", "Organic Compounds Containing Oxygen",
            listOf("Alcohols, phenols & ethers", "Aldehydes & ketones (nucleophilic addition, aldol, Cannizzaro)", "Carboxylic acids & acidity trends"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 18, "Unit 18", "Organic Compounds Containing Nitrogen",
            listOf("Amines preparation & basicity", "Gabriel phthalimide & Hoffmann bromamide", "Diazonium salts & coupling reactions"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 19, "Unit 19", "Biomolecules",
            listOf("Carbohydrates & glucose structure", "Amino acids & proteins", "Enzymes, vitamins & nucleic acids (DNA/RNA)"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "CHEMISTRY", 20, "Unit 20", "Principles Related to Practical Chemistry",
            listOf("Salt analysis (cations & anions)", "Functional group tests", "Redox & acid-base titrations", "Enthalpy & kinetics lab principles"), "CLASS_12"),

        // ==================== MATHEMATICS (14 Official Units) ====================
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 1, "Unit 1", "Sets, Relations, and Functions",
            listOf("Set operations & Venn diagrams", "Equivalence relations", "Injective, surjective & bijective functions", "Composition & inverse functions"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 2, "Unit 2", "Complex Numbers and Quadratic Equations",
            listOf("Argand plane, modulus & argument", "Quadratic roots & Vieta's relations", "Discriminant & location of roots"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 3, "Unit 3", "Matrices and Determinants",
            listOf("Matrix algebra & transpose", "Determinant properties & cofactors", "Adjoint & inverse", "System of linear equations"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 4, "Unit 4", "Permutations and Combinations",
            listOf("Fundamental counting principle", "Permutations with/without repetition", "Combinations & distributions"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 5, "Unit 5", "Binomial Theorem and Its Simple Applications",
            listOf("Binomial expansion for positive integral index", "General & middle terms", "Properties of binomial coefficients"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 6, "Unit 6", "Sequence and Series",
            listOf("Arithmetic Progression (AP)", "Geometric Progression (GP)", "AM-GM inequality", "Sum of infinite GP"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 7, "Unit 7", "Limit, Continuity, and Differentiability",
            listOf("Standard limits & L'Hopital concepts", "Continuity & differentiability", "Differentiation rules", "Maxima, minima & monotonicity"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 8, "Unit 8", "Integral Calculus",
            listOf("Indefinite integrals & substitution", "Integration by parts & partial fractions", "Definite integral properties & King's rule", "Area bounded by curves"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 9, "Unit 9", "Differential Equations",
            listOf("Order & degree", "Variable separable", "Homogeneous equations", "Linear first-order differential equations"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 10, "Unit 10", "Coordinate Geometry",
            listOf("Straight lines & family of lines", "Circles & tangents", "Parabola, ellipse & hyperbola standard forms"), "CLASS_11"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 11, "Unit 11", "Three Dimensional Geometry",
            listOf("Direction cosines & ratios", "Equations of line in 3D", "Angle & shortest distance between skew lines"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 12, "Unit 12", "Vector Algebra",
            listOf("Vector addition & components", "Scalar (dot) product", "Vector (cross) product", "Geometrical applications"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 13, "Unit 13", "Statistics and Probability",
            listOf("Mean, median, variance & standard deviation", "Conditional probability", "Bayes' theorem", "Random variable & distribution"), "CLASS_12"),
        ch(JEE_MAIN_VERSION_ID, "JEE_MAIN", "MATHEMATICS", 14, "Unit 14", "Trigonometry",
            listOf("Trigonometric identities & equations", "Multiple/submultiple angles", "Inverse trigonometric functions & principal values"), "CLASS_11"),
    )

    fun buildJeeAdvancedChapters(): List<ExamSyllabusChapterEntity> = listOf(
        // Physics (JEE Advanced Framework)
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "PHYSICS", 1, "General Physics", "Units, Dimensions & Error Analysis",
            listOf("Vernier calipers & screw gauge", "Significant figures", "Dimensional analysis", "Experimental error propagation"), "CLASS_11"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "PHYSICS", 2, "Mechanics", "Kinematics & Newton's Laws",
            listOf("Relative & projectile motion", "Friction & constraints", "Circular dynamics", "Non-inertial frames"), "CLASS_11"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "PHYSICS", 3, "Mechanics", "Work, Energy, COM & Rotational Dynamics",
            listOf("Work-energy theorem", "Collisions & variable mass", "Angular momentum conservation", "Toppling & rolling"), "CLASS_11"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "PHYSICS", 4, "Mechanics", "Gravitation, Elasticity & Fluid Mechanics",
            listOf("Kepler's laws & potential", "Fluid statics & Bernoulli", "Surface tension & viscosity"), "CLASS_11"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "PHYSICS", 5, "Thermal Physics", "Calorimetry, KTG & Thermodynamics",
            listOf("Thermal expansion & conduction", "Ideal gases & cycles", "First & second laws", "Blackbody radiation"), "CLASS_11"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "PHYSICS", 6, "Electricity & Magnetism", "Electrostatics & Capacitance",
            listOf("Gauss's law & conductors", "Dielectrics", "RC circuits & energy density"), "CLASS_12"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "PHYSICS", 7, "Electricity & Magnetism", "Current Electricity, Magnetism & EMI",
            listOf("Kirchhoff & symmetry", "Biot-Savart & Ampere", "Faraday/Lenz & LR/LC/LCR circuits"), "CLASS_12"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "PHYSICS", 8, "Optics", "Geometrical & Wave Optics",
            listOf("Snell's law, prism & lensmaker", "Interference (YDSE) & thin films", "Single-slit diffraction"), "CLASS_12"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "PHYSICS", 9, "Modern Physics", "Quantum, Atomic & Nuclear Physics",
            listOf("Photoelectric effect & X-rays", "Bohr model", "Radioactive decay law & nuclear reactions"), "CLASS_12"),

        // Chemistry (JEE Advanced Framework)
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "CHEMISTRY", 1, "Physical Chemistry", "Mole Concept, Gases & Atomic Structure",
            listOf("Stoichiometry & redox", "Wave mechanical model & orbitals", "Real gas deviations"), "CLASS_11"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "CHEMISTRY", 2, "Physical Chemistry", "Chemical Bonding & Thermodynamics",
            listOf("MOT & hybridization", "First/Second laws & Gibbs free energy", "Hess's law"), "CLASS_11"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "CHEMISTRY", 3, "Physical Chemistry", "Equilibrium, Solutions, Electrochemistry & Kinetics",
            listOf("Buffers & solubility equilibria", "Colligative properties", "Nernst & Faraday", "First-order kinetics & Arrhenius"), "CLASS_12"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "CHEMISTRY", 4, "Inorganic Chemistry", "Periodic Properties, Blocks & Metallurgy",
            listOf("Periodicity & anomalies", "s, p, d, f block reactions", "Principles of extraction"), "CLASS_12"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "CHEMISTRY", 5, "Inorganic Chemistry", "Coordination Compounds & Qualitative Analysis",
            listOf("CFT, isomerism & colour", "Cation/anion confirmatory tests"), "CLASS_12"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "CHEMISTRY", 6, "Organic Chemistry", "GOC, Stereochemistry & Hydrocarbons",
            listOf("Acidity/basicity & aromaticity", "R/S, E/Z & conformational analysis", "Alkenes, alkynes & arenes"), "CLASS_11"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "CHEMISTRY", 7, "Organic Chemistry", "Functional Groups, Biomolecules & Polymers",
            listOf("SN1/SN2/E1/E2", "Carbonyls, amines & named reactions", "Carbohydrates, amino acids & polymers"), "CLASS_12"),

        // Mathematics (JEE Advanced Framework)
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "MATHEMATICS", 1, "Algebra", "Complex Numbers, Quadratics & Progressions",
            listOf("De Moivre & roots of unity", "Location of roots", "AP/GP/AM-GM"), "CLASS_11"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "MATHEMATICS", 2, "Algebra", "Matrices, Determinants, P&C & Binomial",
            listOf("Adjoint/inverse & linear systems", "Derangements & multinomial", "Binomial identities"), "CLASS_12"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "MATHEMATICS", 3, "Trigonometry", "Trigonometric Equations & Inverse Trig",
            listOf("Identities & general solutions", "Domain/range of inverse trig", "Properties of triangles"), "CLASS_11"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "MATHEMATICS", 4, "Analytical Geometry", "Lines, Circles & Conic Sections",
            listOf("Parametric forms, tangents & normals", "Director circles & chords", "Parabola, ellipse, hyperbola"), "CLASS_11"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "MATHEMATICS", 5, "Calculus", "Differential, Integral & Differential Equations",
            listOf("Limits, LMVT & Rolle's theorem", "Definite integration & Leibniz rule", "Linear/Bernoulli DEs"), "CLASS_12"),
        ch(JEE_ADV_VERSION_ID, "JEE_ADVANCED", "MATHEMATICS", 6, "Vectors & Probability", "Vectors, 3D Geometry & Probability",
            listOf("Scalar/vector triple products", "Lines & planes in 3D", "Bayes' theorem & random variables"), "CLASS_12"),
    )

    fun buildAllChapters(): List<ExamSyllabusChapterEntity> = buildJeeMainChapters() + buildJeeAdvancedChapters()
}
