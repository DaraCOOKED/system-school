export const strings = {
  school: "PSE Institute",
  department: "School of Business",
  homeTitle: "Request Services",
  homeDescription: "Submit requests to the School of Business administration office. Choose a service below.",
  services: [
    { title: "Material Request", description: "Request supplies and materials for your work.", href: "/requests/material", active: true },
    { title: "Event Support Request", description: "Support for School of Business events.", active: false },
    { title: "Archived File Request (IN & OUT)", description: "Request access to archived records.", active: false },
    { title: "Copying Request", description: "Request document copying services.", active: false },
  ],
  comingSoon: "Coming Soon",
  admin: "Admin",
} as const;
