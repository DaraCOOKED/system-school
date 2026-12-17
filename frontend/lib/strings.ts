export const strings = {
  school: "PSE Institute",
  department: "School of Business",
  homeTitle: "Request Services",
  homeDescription: "Submit requests to the School of Business administration office. Choose a service below.",
  services: [
    { title: "Material Request", description: "Request supplies and materials for your work.", href: "/requests/material" },
    { title: "Event Support Request", description: "Support for School of Business events.", href: "/requests/event-support" },
    { title: "Archived File Request (IN & OUT)", description: "Request access to archived records.", href: "/requests/archived-files" },
    { title: "Copying Request", description: "Request document copying services.", href: "/requests/copying" },
  ],
  admin: "Admin",
} as const;
